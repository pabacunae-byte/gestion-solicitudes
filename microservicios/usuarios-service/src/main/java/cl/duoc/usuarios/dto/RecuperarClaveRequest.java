package cl.duoc.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Paso 1 de "¿Olvidaste tu clave?": pedir un código (POST /api/auth/recuperar). */
public record RecuperarClaveRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Formato de correo no válido")
        String correo
) {
}
