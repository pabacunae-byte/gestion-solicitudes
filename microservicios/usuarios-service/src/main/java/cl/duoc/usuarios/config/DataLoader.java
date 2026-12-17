package cl.duoc.usuarios.config;

import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import cl.duoc.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Al arrancar, se asegura de que existan las 4 cuentas de prueba (una por rol).
 * Con una base nueva quedan con estos ids, que son los que usan las solicitudes de ejemplo:
 *   1 alumno@demo.cl     / demo123     SOLICITANTE
 *   2 tecnico@demo.cl    / tecnico123  TECNICO
 *   3 supervisor@demo.cl / super123    SUPERVISOR
 *   4 admin@demo.cl      / admin123    ADMIN
 * Además convierte el rol antiguo "CLIENTE" (versión EP4) en SOLICITANTE.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder encriptador;

    public DataLoader(UsuarioRepository repositorio, PasswordEncoder encriptador) {
        this.repositorio = repositorio;
        this.encriptador = encriptador;
    }

    @Override
    public void run(String... args) {
        crearSiNoExiste("Alumno Demo", "alumno@demo.cl", "demo123", Rol.SOLICITANTE);
        crearSiNoExiste("Técnico Demo", "tecnico@demo.cl", "tecnico123", Rol.TECNICO);
        crearSiNoExiste("Supervisora Demo", "supervisor@demo.cl", "super123", Rol.SUPERVISOR);
        crearSiNoExiste("Administrador", "admin@demo.cl", "admin123", Rol.ADMIN);

        for (Usuario antiguo : repositorio.findByRolOrderByNombreAsc("CLIENTE")) {
            antiguo.setRol(Rol.SOLICITANTE.name());
            repositorio.save(antiguo);
        }
    }

    private void crearSiNoExiste(String nombre, String correo, String clave, Rol rol) {
        if (repositorio.existsByCorreoIgnoreCase(correo)) {
            return;
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setCorreo(correo);
        usuario.setClaveHash(encriptador.encode(clave));
        usuario.setRol(rol.name());
        usuario.setFechaRegistro(LocalDateTime.now());
        repositorio.save(usuario);
    }
}
