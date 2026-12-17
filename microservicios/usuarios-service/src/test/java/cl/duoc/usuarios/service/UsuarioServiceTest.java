package cl.duoc.usuarios.service;

import cl.duoc.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.usuarios.dto.CambiarClaveRequest;
import cl.duoc.usuarios.dto.LoginRequest;
import cl.duoc.usuarios.dto.RecuperacionResponse;
import cl.duoc.usuarios.dto.RegistroRequest;
import cl.duoc.usuarios.dto.RestablecerClaveRequest;
import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.exception.AccesoDenegadoException;
import cl.duoc.usuarios.exception.CorreoDuplicadoException;
import cl.duoc.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.usuarios.exception.ReglaNegocioException;
import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import cl.duoc.usuarios.repository.UsuarioRepository;
import cl.duoc.usuarios.seguridad.Actor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del servicio de usuarios. El repositorio es un mock;
 * el encriptador BCrypt es el real (para probar que el hash funciona de verdad)
 * y el reloj es fijo (para probar el vencimiento del código de recuperación).
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final Instant AHORA = Instant.parse("2026-12-16T15:00:00Z");

    @Mock
    private UsuarioRepository repositorio;

    private final BCryptPasswordEncoder encriptador = new BCryptPasswordEncoder();
    private UsuarioService servicio;

    private final Actor alumno = new Actor(1L, Rol.SOLICITANTE);
    private final Actor tecnico = new Actor(2L, Rol.TECNICO);
    private final Actor supervisor = new Actor(3L, Rol.SUPERVISOR);
    private final Actor admin = new Actor(4L, Rol.ADMIN);

    @BeforeEach
    void setUp() {
        servicio = new UsuarioService(repositorio, encriptador, Clock.fixed(AHORA, ZONA));
    }

    private LocalDateTime ahora() {
        return LocalDateTime.ofInstant(AHORA, ZONA);
    }

    private Usuario guardado(String clavePlana) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Alumno Demo");
        u.setCorreo("alumno@demo.cl");
        u.setClaveHash(encriptador.encode(clavePlana));
        u.setRol(Rol.SOLICITANTE.name());
        u.setFechaRegistro(ahora());
        return u;
    }

    private void guardarDevuelveLoMismo() {
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------------ registro y login

    @Test
    void registrarGuardaHashYRolSolicitante() {
        when(repositorio.existsByCorreoIgnoreCase("nuevo@demo.cl")).thenReturn(false);
        when(repositorio.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });

        UsuarioResponse r = servicio.registrar(new RegistroRequest("  Ana Pérez ", " Nuevo@Demo.cl ", "clave123"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorio).save(captor.capture());
        Usuario enBd = captor.getValue();

        assertEquals(5L, r.id());
        assertEquals("Ana Pérez", r.nombre());
        assertEquals("nuevo@demo.cl", r.correo());           // correo normalizado
        assertEquals("SOLICITANTE", r.rol());                 // toda cuenta nueva parte como solicitante
        assertNotEquals("clave123", enBd.getClaveHash());     // nunca en texto plano
        assertTrue(encriptador.matches("clave123", enBd.getClaveHash()));
    }

    @Test
    void registrarCorreoRepetidoLanzaExcepcion() {
        when(repositorio.existsByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class,
                () -> servicio.registrar(new RegistroRequest("Otro", "alumno@demo.cl", "clave123")));
        verify(repositorio, never()).save(any());
    }

    @Test
    void loginCorrectoDevuelveUsuarioConSuRol() {
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(guardado("demo123")));

        UsuarioResponse r = servicio.login(new LoginRequest("ALUMNO@demo.cl", "demo123"));

        assertEquals(1L, r.id());
        assertEquals("SOLICITANTE", r.rol());
    }

    @Test
    void loginConClaveIncorrectaLanza401() {
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(guardado("demo123")));

        assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login(new LoginRequest("alumno@demo.cl", "otraclave")));
    }

    @Test
    void loginConCorreoInexistenteLanza401ConElMismoMensaje() {
        when(repositorio.findByCorreoIgnoreCase("nadie@demo.cl")).thenReturn(Optional.empty());

        CredencialesInvalidasException e = assertThrows(CredencialesInvalidasException.class,
                () -> servicio.login(new LoginRequest("nadie@demo.cl", "demo123")));
        assertEquals("Correo o clave incorrectos", e.getMessage());
    }

    // ------------------------------------------------------------------ recuperación de clave

    @Test
    void solicitarRecuperacionGuardaElHashDelCodigoYSuVencimiento() {
        Usuario usuario = guardado("demo123");
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(usuario));
        guardarDevuelveLoMismo();

        RecuperacionResponse r = servicio.solicitarRecuperacion(" Alumno@Demo.cl ");

        assertTrue(r.codigo().matches("\\d{6}"));
        assertEquals(UsuarioService.MINUTOS_VIGENCIA_CODIGO, r.minutosVigencia());
        assertNotEquals(r.codigo(), usuario.getCodigoRecuperacionHash());      // se guarda el hash
        assertTrue(encriptador.matches(r.codigo(), usuario.getCodigoRecuperacionHash()));
        assertEquals(ahora().plusMinutes(15), usuario.getCodigoRecuperacionVence());
    }

    @Test
    void solicitarRecuperacionDeCorreoInexistenteLanza404() {
        when(repositorio.findByCorreoIgnoreCase("nadie@demo.cl")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.solicitarRecuperacion("nadie@demo.cl"));
    }

    @Test
    void restablecerConCodigoCorrectoCambiaLaClaveYAnulaElCodigo() {
        Usuario usuario = guardado("demo123");
        usuario.setCodigoRecuperacionHash(encriptador.encode("123456"));
        usuario.setCodigoRecuperacionVence(ahora().plusMinutes(10));
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(usuario));
        guardarDevuelveLoMismo();

        servicio.restablecerClave(new RestablecerClaveRequest("alumno@demo.cl", "123456", "nueva123"));

        assertTrue(encriptador.matches("nueva123", usuario.getClaveHash()));
        assertNull(usuario.getCodigoRecuperacionHash());     // el código ya no se puede reutilizar
        assertNull(usuario.getCodigoRecuperacionVence());
    }

    @Test
    void restablecerConCodigoIncorrectoLanzaReglaDeNegocio() {
        Usuario usuario = guardado("demo123");
        usuario.setCodigoRecuperacionHash(encriptador.encode("123456"));
        usuario.setCodigoRecuperacionVence(ahora().plusMinutes(10));
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(usuario));

        assertThrows(ReglaNegocioException.class, () ->
                servicio.restablecerClave(new RestablecerClaveRequest("alumno@demo.cl", "999999", "nueva123")));
        verify(repositorio, never()).save(any());
    }

    @Test
    void restablecerConCodigoVencidoLanzaReglaDeNegocio() {
        Usuario usuario = guardado("demo123");
        usuario.setCodigoRecuperacionHash(encriptador.encode("123456"));
        usuario.setCodigoRecuperacionVence(ahora().minusMinutes(1));
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(usuario));

        assertThrows(ReglaNegocioException.class, () ->
                servicio.restablecerClave(new RestablecerClaveRequest("alumno@demo.cl", "123456", "nueva123")));
    }

    @Test
    void restablecerSinHaberPedidoCodigoLanzaReglaDeNegocio() {
        when(repositorio.findByCorreoIgnoreCase("alumno@demo.cl")).thenReturn(Optional.of(guardado("demo123")));

        assertThrows(ReglaNegocioException.class, () ->
                servicio.restablecerClave(new RestablecerClaveRequest("alumno@demo.cl", "123456", "nueva123")));
    }

    // ------------------------------------------------------------------ perfil

    @Test
    void obtenerLaPropiaFichaFunciona() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));

        assertEquals("Alumno Demo", servicio.obtener(alumno, 1L).nombre());
    }

    @Test
    void unSolicitanteNoPuedeVerLaFichaDeOtro() {
        assertThrows(AccesoDenegadoException.class, () -> servicio.obtener(alumno, 2L));
    }

    @Test
    void elSupervisorPuedeVerCualquierFicha() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));

        assertEquals(1L, servicio.obtener(supervisor, 1L).id());
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(repositorio.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(admin, 9L));
    }

    @Test
    void actualizarPerfilCambiaNombreYCorreo() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));
        when(repositorio.existsByCorreoIgnoreCase("ana@demo.cl")).thenReturn(false);
        guardarDevuelveLoMismo();

        UsuarioResponse r = servicio.actualizarPerfil(alumno, 1L, new ActualizarPerfilRequest(" Ana Soto ", "ANA@demo.cl"));

        assertEquals("Ana Soto", r.nombre());
        assertEquals("ana@demo.cl", r.correo());
        assertEquals("SOLICITANTE", r.rol());       // el perfil no cambia el rol
    }

    @Test
    void actualizarPerfilConCorreoDeOtraCuentaLanza409() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));
        when(repositorio.existsByCorreoIgnoreCase("tecnico@demo.cl")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class, () ->
                servicio.actualizarPerfil(alumno, 1L, new ActualizarPerfilRequest("Alumno", "tecnico@demo.cl")));
    }

    @Test
    void actualizarPerfilManteniendoElMismoCorreoNoLoRevisaComoDuplicado() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));
        guardarDevuelveLoMismo();

        UsuarioResponse r = servicio.actualizarPerfil(alumno, 1L, new ActualizarPerfilRequest("Alumno Nuevo", "alumno@demo.cl"));

        assertEquals("Alumno Nuevo", r.nombre());
        verify(repositorio, never()).existsByCorreoIgnoreCase(any());
    }

    @Test
    void nadiePuedeEditarElPerfilDeOtro() {
        assertThrows(AccesoDenegadoException.class, () ->
                servicio.actualizarPerfil(admin, 1L, new ActualizarPerfilRequest("Hackeado", "x@demo.cl")));
    }

    @Test
    void cambiarClaveConLaClaveActualCorrecta() {
        Usuario usuario = guardado("demo123");
        when(repositorio.findById(1L)).thenReturn(Optional.of(usuario));
        guardarDevuelveLoMismo();

        servicio.cambiarClave(alumno, 1L, new CambiarClaveRequest("demo123", "nueva456"));

        assertTrue(encriptador.matches("nueva456", usuario.getClaveHash()));
    }

    @Test
    void cambiarClaveConClaveActualIncorrectaLanza409() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () ->
                servicio.cambiarClave(alumno, 1L, new CambiarClaveRequest("otra", "nueva456")));
        assertEquals("La clave actual no es correcta", e.getMessage());
    }

    @Test
    void cambiarClavePorLaMismaLanza409() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));

        assertThrows(ReglaNegocioException.class, () ->
                servicio.cambiarClave(alumno, 1L, new CambiarClaveRequest("demo123", "demo123")));
    }

    // ------------------------------------------------------------------ administración por rol

    @Test
    void elSupervisorListaSoloLosTecnicos() {
        Usuario tec = guardado("x");
        tec.setRol(Rol.TECNICO.name());
        when(repositorio.findByRolOrderByNombreAsc("TECNICO")).thenReturn(List.of(tec));

        List<UsuarioResponse> r = servicio.listar(supervisor, "tecnico");

        assertEquals(1, r.size());
        assertEquals("TECNICO", r.get(0).rol());
    }

    @Test
    void elAdminListaTodos() {
        when(repositorio.findAllByOrderByNombreAsc()).thenReturn(List.of(guardado("x"), guardado("y")));

        assertEquals(2, servicio.listar(admin, null).size());
    }

    @Test
    void listarConRolInexistenteLanza409() {
        assertThrows(ReglaNegocioException.class, () -> servicio.listar(admin, "SUPERHEROE"));
    }

    @Test
    void solicitanteYTecnicoNoPuedenListarUsuarios() {
        assertThrows(AccesoDenegadoException.class, () -> servicio.listar(alumno, null));
        assertThrows(AccesoDenegadoException.class, () -> servicio.listar(tecnico, null));
    }

    @Test
    void elAdminCambiaElRolDeOtroUsuario() {
        when(repositorio.findById(1L)).thenReturn(Optional.of(guardado("demo123")));
        guardarDevuelveLoMismo();

        UsuarioResponse r = servicio.cambiarRol(admin, 1L, "tecnico");

        assertEquals("TECNICO", r.rol());
    }

    @Test
    void elSupervisorNoPuedeCambiarRoles() {
        assertThrows(AccesoDenegadoException.class, () -> servicio.cambiarRol(supervisor, 1L, "ADMIN"));
    }

    @Test
    void elAdminNoPuedeCambiarSuPropioRol() {
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarRol(admin, 4L, "SOLICITANTE"));
    }

    @Test
    void cambiarARolInexistenteLanza409() {
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarRol(admin, 1L, "SUPERHEROE"));
    }

    @Test
    void elAdminEliminaOtraCuenta() {
        Usuario usuario = guardado("demo123");
        when(repositorio.findById(1L)).thenReturn(Optional.of(usuario));

        servicio.eliminar(admin, 1L);

        verify(repositorio).delete(usuario);
    }

    @Test
    void elAdminNoPuedeEliminarSuPropiaCuenta() {
        assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(admin, 4L));
        verify(repositorio, never()).delete(any());
    }

    @Test
    void soloElAdminElimina() {
        assertThrows(AccesoDenegadoException.class, () -> servicio.eliminar(supervisor, 1L));
    }

    @Test
    void eliminarInexistenteLanza404() {
        when(repositorio.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.eliminar(admin, 9L));
    }

    @Test
    void unRolDesconocidoEnLosEncabezadosEsAccesoDenegado() {
        assertThrows(AccesoDenegadoException.class, () -> Actor.desde(1L, "HACKER"));
    }
}
