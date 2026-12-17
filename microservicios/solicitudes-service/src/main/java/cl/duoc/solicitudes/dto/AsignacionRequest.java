package cl.duoc.solicitudes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** PATCH /api/solicitudes/{id}/asignacion (supervisor o admin eligen al técnico). */
public record AsignacionRequest(

        @NotNull(message = "El técnico es obligatorio")
        Long tecnicoId,

        @NotBlank(message = "El nombre del técnico es obligatorio")
        @Size(max = 60, message = "El nombre del técnico es demasiado largo")
        String tecnicoNombre
) {
}
