package cl.duoc.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

/** El administrador cambia el rol de un usuario (PUT /api/usuarios/{id}/rol). */
public record CambiarRolRequest(

        @NotBlank(message = "El rol es obligatorio")
        String rol
) {
}
