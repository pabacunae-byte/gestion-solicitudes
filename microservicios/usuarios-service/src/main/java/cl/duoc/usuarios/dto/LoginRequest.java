package cl.duoc.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Datos que envía la app para iniciar sesión. */
public record LoginRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo no válido")
        String correo,

        @NotBlank(message = "La clave es obligatoria")
        String clave
) {
}
