package cl.duoc.solicitudes.dto;

import jakarta.validation.constraints.NotBlank;

/** PATCH /api/solicitudes/{id}/estado (técnico asignado, supervisor o admin). */
public record CambioEstadoRequest(

        @NotBlank(message = "El estado es obligatorio")
        String estado
) {
}
