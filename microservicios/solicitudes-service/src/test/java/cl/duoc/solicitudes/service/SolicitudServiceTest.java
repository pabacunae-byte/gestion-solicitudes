package cl.duoc.solicitudes.service;

import cl.duoc.solicitudes.dto.AsignacionRequest;
import cl.duoc.solicitudes.dto.SolicitudRequest;
import cl.duoc.solicitudes.dto.SolicitudResponse;
import cl.duoc.solicitudes.exception.AccesoDenegadoException;
import cl.duoc.solicitudes.exception.RecursoNoEncontradoException;
import cl.duoc.solicitudes.exception.ReglaNegocioException;
import cl.duoc.solicitudes.model.EstadoSolicitud;
import cl.duoc.solicitudes.model.Rol;
import cl.duoc.solicitudes.model.Solicitud;
import cl.duoc.solicitudes.repository.SolicitudRepository;
import cl.duoc.solicitudes.seguridad.Actor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del servicio: el repositorio se reemplaza por un mock (Mockito),
 * así se prueban la lógica de negocio y los permisos de cada rol, sin base de datos.
 */
@ExtendWith(MockitoExtension.class)
class SolicitudServiceTest {

    @Mock
    private SolicitudRepository repositorio;

    @InjectMocks
    private SolicitudService servicio;

    private final Actor alumno = new Actor(1L, Rol.SOLICITANTE);
    private final Actor otroAlumno = new Actor(9L, Rol.SOLICITANTE);
    private final Actor tecnico = new Actor(2L, Rol.TECNICO);
    private final Actor otroTecnico = new Actor(8L, Rol.TECNICO);
    private final Actor supervisor = new Actor(3L, Rol.SUPERVISOR);
    private final Actor admin = new Actor(4L, Rol.ADMIN);

    private SolicitudRequest datosValidos() {
        return new SolicitudRequest("  Sitio caído ", "El sitio no carga desde ayer", "Incidente técnico",
                "Sitio web corporativo", null, -33.4378, -70.6505, "Alumno Demo");
    }

    /** Solicitud del alumno (id 1), asignada al técnico (id 2). */
    private Solicitud existente(String estado) {
        Solicitud s = new Solicitud();
        s.setId(10L);
        s.setCodigo("REQ-ABC12345");
        s.setTitulo("Título original");
        s.setDescripcion("Descripción original larga");
        s.setCategoria("Consulta");
        s.setServicio("Soporte técnico");
        s.setEstado(estado);
        s.setUsuarioId(1L);
        s.setTecnicoId(2L);
        s.setTecnicoNombre("Técnico Demo");
        s.setFechaCreacion(LocalDateTime.of(2026, 11, 1, 10, 0));
        s.setFechaActualizacion(LocalDateTime.of(2026, 11, 1, 10, 0));
        return s;
    }

    private void conExistente(String estado) {
        when(repositorio.findById(10L)).thenReturn(Optional.of(existente(estado)));
    }

    private void guardarDevuelveLoMismo() {
        when(repositorio.save(any(Solicitud.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ------------------------------------------------------------------ listar y ver

    @Test
    void elSolicitanteVeSoloLasSuyas() {
        when(repositorio.findByUsuarioIdOrderByIdDesc(1L)).thenReturn(List.of(existente(EstadoSolicitud.RECIBIDA)));

        assertEquals(1, servicio.listar(alumno).size());
        verify(repositorio, never()).findAllByOrderByIdDesc();
    }

    @Test
    void elTecnicoVeSoloLasAsignadas() {
        when(repositorio.findByTecnicoIdOrderByIdDesc(2L)).thenReturn(List.of(existente(EstadoSolicitud.EN_PROCESO)));

        List<SolicitudResponse> lista = servicio.listar(tecnico);

        assertEquals(2L, lista.get(0).tecnicoId());
    }

    @Test
    void supervisorYAdminVenTodas() {
        when(repositorio.findAllByOrderByIdDesc()).thenReturn(List.of(existente("Recibida"), existente("Resuelta")));

        assertEquals(2, servicio.listar(supervisor).size());
        assertEquals(2, servicio.listar(admin).size());
    }

    @Test
    void obtenerSolicitudPropiaFunciona() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertEquals("REQ-ABC12345", servicio.obtener(alumno, 10L).codigo());
    }

    @Test
    void unSolicitanteNoPuedeVerLaDeOtro() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertThrows(AccesoDenegadoException.class, () -> servicio.obtener(otroAlumno, 10L));
    }

    @Test
    void unTecnicoNoPuedeVerUnaQueNoTieneAsignada() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertThrows(AccesoDenegadoException.class, () -> servicio.obtener(otroTecnico, 10L));
    }

    @Test
    void obtenerInexistenteLanza404() {
        when(repositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener(admin, 99L));
    }

    // ------------------------------------------------------------------ crear

    @Test
    void crearParteEnRecibidaSinTecnicoYConElDuenoDelEncabezado() {
        when(repositorio.existsByCodigo(anyString())).thenReturn(false);
        guardarDevuelveLoMismo();

        SolicitudResponse r = servicio.crear(alumno, datosValidos());

        assertEquals(EstadoSolicitud.RECIBIDA, r.estado());
        assertEquals("Sitio caído", r.titulo());           // se guarda sin espacios sobrantes
        assertEquals(1L, r.usuarioId());                   // el dueño sale del encabezado, no del JSON
        assertEquals("Alumno Demo", r.solicitanteNombre());
        assertEquals(-33.4378, r.latitud());
        assertNull(r.tecnicoId());
        assertTrue(r.codigo().matches("REQ-[A-F0-9]{8}"));
    }

    @Test
    void siElCodigoGeneradoExisteSeGeneraOtro() {
        when(repositorio.existsByCodigo(anyString())).thenReturn(true, false);
        guardarDevuelveLoMismo();

        servicio.crear(alumno, datosValidos());

        verify(repositorio, org.mockito.Mockito.times(2)).existsByCodigo(anyString());
    }

    @Test
    void soloElSolicitantePuedeCrear() {
        assertThrows(AccesoDenegadoException.class, () -> servicio.crear(tecnico, datosValidos()));
        assertThrows(AccesoDenegadoException.class, () -> servicio.crear(supervisor, datosValidos()));
        verify(repositorio, never()).save(any());
    }

    // ------------------------------------------------------------------ editar

    @Test
    void elDuenoEditaMientrasEstaRecibida() {
        conExistente(EstadoSolicitud.RECIBIDA);
        guardarDevuelveLoMismo();

        SolicitudResponse r = servicio.actualizar(alumno, 10L, datosValidos());

        assertEquals("Sitio caído", r.titulo());
        assertEquals(-70.6505, r.longitud());
        assertEquals(EstadoSolicitud.RECIBIDA, r.estado());   // editar no cambia el estado
    }

    @Test
    void noSePuedeEditarUnaQueYaSeEstaAtendiendo() {
        conExistente(EstadoSolicitud.EN_PROCESO);

        assertThrows(ReglaNegocioException.class, () -> servicio.actualizar(alumno, 10L, datosValidos()));
        verify(repositorio, never()).save(any());
    }

    @Test
    void otroUsuarioNoPuedeEditar() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertThrows(AccesoDenegadoException.class, () -> servicio.actualizar(otroAlumno, 10L, datosValidos()));
        assertThrows(AccesoDenegadoException.class, () -> servicio.actualizar(admin, 10L, datosValidos()));
    }

    // ------------------------------------------------------------------ cambiar estado

    @Test
    void elTecnicoAsignadoCambiaElEstado() {
        conExistente(EstadoSolicitud.EN_PROCESO);
        guardarDevuelveLoMismo();

        SolicitudResponse r = servicio.cambiarEstado(tecnico, 10L, EstadoSolicitud.RESUELTA);

        assertEquals(EstadoSolicitud.RESUELTA, r.estado());
    }

    @Test
    void unTecnicoNoAsignadoNoPuedeCambiarElEstado() {
        conExistente(EstadoSolicitud.EN_PROCESO);

        assertThrows(AccesoDenegadoException.class,
                () -> servicio.cambiarEstado(otroTecnico, 10L, EstadoSolicitud.RESUELTA));
    }

    @Test
    void elTecnicoNoPuedeCerrar() {
        conExistente(EstadoSolicitud.RESUELTA);

        assertThrows(AccesoDenegadoException.class,
                () -> servicio.cambiarEstado(tecnico, 10L, EstadoSolicitud.CERRADA));
    }

    @Test
    void elSupervisorCierraUnaResuelta() {
        conExistente(EstadoSolicitud.RESUELTA);
        guardarDevuelveLoMismo();

        assertEquals(EstadoSolicitud.CERRADA, servicio.cambiarEstado(supervisor, 10L, EstadoSolicitud.CERRADA).estado());
    }

    @Test
    void unaCerradaYaNoCambia() {
        conExistente(EstadoSolicitud.CERRADA);

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class,
                () -> servicio.cambiarEstado(admin, 10L, EstadoSolicitud.EN_PROCESO));
        assertEquals("Una solicitud cerrada no se puede modificar", e.getMessage());
    }

    @Test
    void estadoInexistenteLanzaReglaDeNegocio() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarEstado(supervisor, 10L, "Inventado"));
    }

    @Test
    void elSolicitanteNoCambiaEstados() {
        assertThrows(AccesoDenegadoException.class,
                () -> servicio.cambiarEstado(alumno, 10L, EstadoSolicitud.RESUELTA));
    }

    // ------------------------------------------------------------------ asignar técnico

    @Test
    void elSupervisorAsignaUnTecnico() {
        conExistente(EstadoSolicitud.RECIBIDA);
        guardarDevuelveLoMismo();

        SolicitudResponse r = servicio.asignarTecnico(supervisor, 10L, new AsignacionRequest(8L, " Otro Técnico "));

        ArgumentCaptor<Solicitud> captor = ArgumentCaptor.forClass(Solicitud.class);
        verify(repositorio).save(captor.capture());
        assertEquals(8L, captor.getValue().getTecnicoId());
        assertEquals("Otro Técnico", r.tecnicoNombre());
    }

    @Test
    void elTecnicoNoPuedeAsignar() {
        assertThrows(AccesoDenegadoException.class,
                () -> servicio.asignarTecnico(tecnico, 10L, new AsignacionRequest(2L, "Yo")));
    }

    @Test
    void noSeReasignaUnaCerrada() {
        conExistente(EstadoSolicitud.CERRADA);

        assertThrows(ReglaNegocioException.class,
                () -> servicio.asignarTecnico(admin, 10L, new AsignacionRequest(2L, "Técnico Demo")));
    }

    // ------------------------------------------------------------------ eliminar

    @Test
    void elDuenoEliminaSiSigueRecibida() {
        Solicitud s = existente(EstadoSolicitud.RECIBIDA);
        when(repositorio.findById(10L)).thenReturn(Optional.of(s));

        servicio.eliminar(alumno, 10L);

        verify(repositorio).delete(s);
    }

    @Test
    void elDuenoNoEliminaUnaQueYaSeAtiende() {
        conExistente(EstadoSolicitud.EN_PROCESO);

        assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(alumno, 10L));
        verify(repositorio, never()).delete(any());
    }

    @Test
    void elAdminEliminaCualquiera() {
        Solicitud s = existente(EstadoSolicitud.CERRADA);
        when(repositorio.findById(10L)).thenReturn(Optional.of(s));

        servicio.eliminar(admin, 10L);

        verify(repositorio).delete(s);
    }

    @Test
    void elSupervisorNoElimina() {
        conExistente(EstadoSolicitud.RECIBIDA);

        assertThrows(AccesoDenegadoException.class, () -> servicio.eliminar(supervisor, 10L));
    }

    @Test
    void eliminarInexistenteLanza404() {
        when(repositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicio.eliminar(admin, 99L));
        verify(repositorio, never()).delete(any());
    }
}
