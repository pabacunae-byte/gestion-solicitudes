package cl.duoc.solicitudes.dto;

import cl.duoc.solicitudes.model.Solicitud;

import java.time.format.DateTimeFormatter;

/**
 * Lo que el microservicio responde a la app. Se separa de la entidad para no exponer
 * la estructura interna de la base de datos y para entregar las fechas ya formateadas.
 */
public record SolicitudResponse(
        Long id,
        String codigo,
        String titulo,
        String descripcion,
        String categoria,
        String servicio,
        String estado,
        String evidenciaUri,
        Double latitud,
        Double longitud,
        Long usuarioId,
        String solicitanteNombre,
        Long tecnicoId,
        String tecnicoNombre,
        String fechaCreacion,
        String fechaActualizacion
) {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static SolicitudResponse desde(Solicitud s) {
        return new SolicitudResponse(
                s.getId(),
                s.getCodigo(),
                s.getTitulo(),
                s.getDescripcion(),
                s.getCategoria(),
                s.getServicio(),
                s.getEstado(),
                s.getEvidenciaUri(),
                s.getLatitud(),
                s.getLongitud(),
                s.getUsuarioId(),
                s.getSolicitanteNombre(),
                s.getTecnicoId(),
                s.getTecnicoNombre(),
                s.getFechaCreacion().format(FORMATO),
                s.getFechaActualizacion().format(FORMATO)
        );
    }
}
