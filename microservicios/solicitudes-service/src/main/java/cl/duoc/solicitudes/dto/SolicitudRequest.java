package cl.duoc.solicitudes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos que el SOLICITANTE envía para crear (POST) o editar (PUT) una solicitud.
 * Las anotaciones validan el JSON antes de llegar al servicio; si algo falla se responde 400.
 * El código, el estado, el dueño (sale del encabezado X-Usuario-Id) y las fechas los asigna el servidor.
 */
public record SolicitudRequest(

        @NotBlank(message = "El título es obligatorio")
        @Size(min = 5, max = 60, message = "El título debe tener entre 5 y 60 caracteres")
        String titulo,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 500, message = "La descripción debe tener entre 10 y 500 caracteres")
        String descripcion,

        @NotBlank(message = "La categoría es obligatoria")
        String categoria,

        @NotBlank(message = "El servicio es obligatorio")
        String servicio,

        String evidenciaUri,

        @DecimalMin(value = "-90.0", message = "Latitud fuera de rango")
        @DecimalMax(value = "90.0", message = "Latitud fuera de rango")
        Double latitud,

        @DecimalMin(value = "-180.0", message = "Longitud fuera de rango")
        @DecimalMax(value = "180.0", message = "Longitud fuera de rango")
        Double longitud,

        @Size(max = 60, message = "El nombre del solicitante es demasiado largo")
        String solicitanteNombre
) {
}
