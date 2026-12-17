package cl.duoc.usuarios.dto;

import cl.duoc.usuarios.model.Usuario;

/** Lo que se responde a la app. No incluye la clave ni su hash. */
public record UsuarioResponse(Long id, String nombre, String correo, String rol) {

    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol());
    }
}
