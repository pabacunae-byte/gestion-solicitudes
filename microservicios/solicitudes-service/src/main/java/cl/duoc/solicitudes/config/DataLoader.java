package cl.duoc.solicitudes.config;

import cl.duoc.solicitudes.model.EstadoSolicitud;
import cl.duoc.solicitudes.model.Solicitud;
import cl.duoc.solicitudes.repository.SolicitudRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Carga datos de ejemplo la primera vez que arranca el microservicio (si la tabla está vacía).
 * Usa los ids de las cuentas de prueba del microservicio de usuarios:
 *   1 = Alumno Demo (solicitante) · 2 = Técnico Demo (técnico)
 * Así cada rol ve algo apenas inicia sesión.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private static final long ID_ALUMNO = 1L;
    private static final long ID_TECNICO = 2L;

    private final SolicitudRepository repositorio;

    public DataLoader(SolicitudRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public void run(String... args) {
        if (repositorio.count() > 0) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();

        // Asignada al técnico y en proceso, con ubicación (Plaza de Armas, Santiago)
        guardar("REQ-DEMO0001", "Sitio web caído",
                "El sitio corporativo no carga desde esta mañana en ningún navegador.",
                "Incidente técnico", "Sitio web corporativo", EstadoSolicitud.EN_PROCESO,
                -33.4378, -70.6505, ahora.minusDays(2), true);

        // Recién creada, sin técnico: el supervisor debe asignarla
        guardar("REQ-DEMO0002", "Crear cuenta de correo",
                "Necesitamos una cuenta nueva para la persona que entra a ventas.",
                "Soporte de correo", "Correo electrónico", EstadoSolicitud.RECIBIDA,
                null, null, ahora.minusHours(5), false);

        // Ya resuelta por el técnico: el supervisor puede cerrarla
        guardar("REQ-DEMO0003", "Renovar dominio",
                "El dominio de la empresa vence a fin de mes y hay que renovarlo.",
                "Hosting", "Hosting y dominio", EstadoSolicitud.RESUELTA,
                null, null, ahora.minusDays(6), true);
    }

    private void guardar(String codigo, String titulo, String descripcion, String categoria, String servicio,
                         String estado, Double latitud, Double longitud, LocalDateTime fecha, boolean asignada) {
        Solicitud s = new Solicitud();
        s.setCodigo(codigo);
        s.setTitulo(titulo);
        s.setDescripcion(descripcion);
        s.setCategoria(categoria);
        s.setServicio(servicio);
        s.setEstado(estado);
        s.setLatitud(latitud);
        s.setLongitud(longitud);
        s.setUsuarioId(ID_ALUMNO);
        s.setSolicitanteNombre("Alumno Demo");
        if (asignada) {
            s.setTecnicoId(ID_TECNICO);
            s.setTecnicoNombre("Técnico Demo");
        }
        s.setFechaCreacion(fecha);
        s.setFechaActualizacion(fecha);
        repositorio.save(s);
    }
}
