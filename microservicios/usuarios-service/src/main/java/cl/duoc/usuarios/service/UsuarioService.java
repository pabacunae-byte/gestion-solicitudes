package cl.duoc.usuarios.service;

import cl.duoc.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.usuarios.dto.CambiarClaveRequest;
import cl.duoc.usuarios.dto.LoginRequest;
import cl.duoc.usuarios.dto.RecuperacionResponse;
import cl.duoc.usuarios.dto.RegistroRequest;
import cl.duoc.usuarios.dto.RestablecerClaveRequest;
import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.exception.CorreoDuplicadoException;
import cl.duoc.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.usuarios.exception.ReglaNegocioException;
import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import cl.duoc.usuarios.repository.UsuarioRepository;
import cl.duoc.usuarios.seguridad.Actor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Lógica de negocio de usuarios: registro, inicio de sesión, perfil, recuperación de clave
 * y administración de roles. Las reglas de permisos por rol también se revisan aquí.
 */
@Service
public class UsuarioService {

    /** Minutos que dura un código de recuperación. */
    public static final int MINUTOS_VIGENCIA_CODIGO = 15;

    private final UsuarioRepository repositorio;
    private final PasswordEncoder encriptador;
    private final Clock reloj;
    private final SecureRandom aleatorio = new SecureRandom();

    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder encriptador, Clock reloj) {
        this.repositorio = repositorio;
        this.encriptador = encriptador;
        this.reloj = reloj;
    }

    // ------------------------------------------------------------------ cuenta y sesión

    /** Crea una cuenta nueva. Toda cuenta nueva parte como SOLICITANTE; el ADMIN puede cambiarla. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest datos) {
        String correo = normalizar(datos.correo());
        if (repositorio.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoDuplicadoException("Ese correo ya está registrado");
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(datos.nombre().trim());
        nuevo.setCorreo(correo);
        nuevo.setClaveHash(encriptador.encode(datos.clave()));
        nuevo.setRol(Rol.SOLICITANTE.name());
        nuevo.setFechaRegistro(LocalDateTime.now(reloj));

        return UsuarioResponse.desde(repositorio.save(nuevo));
    }

    /** Verifica correo + clave comparando contra el hash BCrypt guardado. */
    @Transactional(readOnly = true)
    public UsuarioResponse login(LoginRequest datos) {
        Usuario usuario = repositorio.findByCorreoIgnoreCase(normalizar(datos.correo()))
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o clave incorrectos"));

        if (!encriptador.matches(datos.clave(), usuario.getClaveHash())) {
            throw new CredencialesInvalidasException("Correo o clave incorrectos");
        }
        return UsuarioResponse.desde(usuario);
    }

    // ------------------------------------------------------------------ recuperación de clave

    /**
     * Paso 1: genera un código de 6 dígitos que vence en 15 minutos.
     * Se guarda solo su hash (igual que una clave) y se devuelve el código para simular el correo.
     */
    @Transactional
    public RecuperacionResponse solicitarRecuperacion(String correo) {
        Usuario usuario = repositorio.findByCorreoIgnoreCase(normalizar(correo))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));

        String codigo = String.format("%06d", aleatorio.nextInt(1_000_000));
        usuario.setCodigoRecuperacionHash(encriptador.encode(codigo));
        usuario.setCodigoRecuperacionVence(LocalDateTime.now(reloj).plusMinutes(MINUTOS_VIGENCIA_CODIGO));
        repositorio.save(usuario);

        return new RecuperacionResponse(
                "Código enviado. Vence en " + MINUTOS_VIGENCIA_CODIGO + " minutos.",
                codigo,
                MINUTOS_VIGENCIA_CODIGO
        );
    }

    /** Paso 2: si el código es correcto y no ha vencido, guarda la clave nueva y anula el código. */
    @Transactional
    public void restablecerClave(RestablecerClaveRequest datos) {
        Usuario usuario = repositorio.findByCorreoIgnoreCase(normalizar(datos.correo()))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));

        boolean sinCodigo = usuario.getCodigoRecuperacionHash() == null || usuario.getCodigoRecuperacionVence() == null;
        if (sinCodigo
                || LocalDateTime.now(reloj).isAfter(usuario.getCodigoRecuperacionVence())
                || !encriptador.matches(datos.codigo(), usuario.getCodigoRecuperacionHash())) {
            throw new ReglaNegocioException("El código no es válido o ya venció");
        }

        usuario.setClaveHash(encriptador.encode(datos.claveNueva()));
        usuario.setCodigoRecuperacionHash(null);
        usuario.setCodigoRecuperacionVence(null);
        repositorio.save(usuario);
    }

    // ------------------------------------------------------------------ perfil (el propio usuario)

    /** Cada usuario solo puede ver su ficha; supervisor y admin pueden ver la de cualquiera. */
    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Actor actor, Long id) {
        if (!actor.es(Rol.SUPERVISOR, Rol.ADMIN)) {
            actor.exigirQueSea(id);
        }
        return UsuarioResponse.desde(buscar(id));
    }

    /** Cambia nombre y correo de la propia cuenta. El correo nuevo no puede estar usado por otro. */
    @Transactional
    public UsuarioResponse actualizarPerfil(Actor actor, Long id, ActualizarPerfilRequest datos) {
        actor.exigirQueSea(id);
        Usuario usuario = buscar(id);

        String correoNuevo = normalizar(datos.correo());
        if (!correoNuevo.equalsIgnoreCase(usuario.getCorreo()) && repositorio.existsByCorreoIgnoreCase(correoNuevo)) {
            throw new CorreoDuplicadoException("Ese correo ya está registrado");
        }

        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(correoNuevo);
        return UsuarioResponse.desde(repositorio.save(usuario));
    }

    /** Cambia la clave de la propia cuenta, verificando antes la clave actual. */
    @Transactional
    public void cambiarClave(Actor actor, Long id, CambiarClaveRequest datos) {
        actor.exigirQueSea(id);
        Usuario usuario = buscar(id);

        if (!encriptador.matches(datos.claveActual(), usuario.getClaveHash())) {
            throw new ReglaNegocioException("La clave actual no es correcta");
        }
        if (datos.claveActual().equals(datos.claveNueva())) {
            throw new ReglaNegocioException("La clave nueva debe ser distinta a la actual");
        }
        usuario.setClaveHash(encriptador.encode(datos.claveNueva()));
        repositorio.save(usuario);
    }

    // ------------------------------------------------------------------ administración

    /**
     * Lista usuarios (opcionalmente filtrados por rol).
     * Supervisor: la usa para elegir a qué técnico asignar. Admin: para administrar cuentas.
     */
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(Actor actor, String filtroRol) {
        actor.exigir(Rol.SUPERVISOR, Rol.ADMIN);

        List<Usuario> usuarios;
        if (filtroRol == null || filtroRol.isBlank()) {
            usuarios = repositorio.findAllByOrderByNombreAsc();
        } else {
            Rol rol = Rol.desde(filtroRol)
                    .orElseThrow(() -> new ReglaNegocioException("Rol no válido: " + filtroRol));
            usuarios = repositorio.findByRolOrderByNombreAsc(rol.name());
        }
        return usuarios.stream().map(UsuarioResponse::desde).toList();
    }

    /** Solo el ADMIN cambia roles, y no puede cambiarse el suyo (para no quedar sin administrador). */
    @Transactional
    public UsuarioResponse cambiarRol(Actor actor, Long id, String rolNuevo) {
        actor.exigir(Rol.ADMIN);
        if (actor.id().equals(id)) {
            throw new ReglaNegocioException("No puedes cambiar tu propio rol");
        }
        Rol rol = Rol.desde(rolNuevo)
                .orElseThrow(() -> new ReglaNegocioException("Rol no válido: " + rolNuevo));

        Usuario usuario = buscar(id);
        usuario.setRol(rol.name());
        return UsuarioResponse.desde(repositorio.save(usuario));
    }

    /** Solo el ADMIN elimina cuentas, y no puede eliminar la suya. */
    @Transactional
    public void eliminar(Actor actor, Long id) {
        actor.exigir(Rol.ADMIN);
        if (actor.id().equals(id)) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta");
        }
        repositorio.delete(buscar(id));
    }

    // ------------------------------------------------------------------ apoyo

    private Usuario buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }

    private String normalizar(String correo) {
        return correo.trim().toLowerCase();
    }
}
