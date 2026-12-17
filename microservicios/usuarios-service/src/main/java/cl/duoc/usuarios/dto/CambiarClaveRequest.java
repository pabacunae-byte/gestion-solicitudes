package cl.duoc.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cambio de clave estando con la sesión iniciada (PUT /api/usuarios/{id}/clave). */
public record CambiarClaveRequest(

        @NotBlank(message = "La clave actual es obligatoria")
        String claveActual,

        @NotBlank(message = "La clave nueva es obligatoria")
        @Size(min = 6, max = 60, message = "La clave nueva debe tener al menos 6 caracteres")
        String claveNueva
) {
}
