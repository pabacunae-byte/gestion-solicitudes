package cl.duoc.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Paso 2 de "¿Olvidaste tu clave?": código + clave nueva (POST /api/auth/restablecer). */
public record RestablecerClaveRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo no válido")
        String correo,

        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = "\\d{6}", message = "El código tiene 6 dígitos")
        String codigo,

        @NotBlank(message = "La clave nueva es obligatoria")
        @Size(min = 6, max = 60, message = "La clave nueva debe tener al menos 6 caracteres")
        String claveNueva
) {
}
