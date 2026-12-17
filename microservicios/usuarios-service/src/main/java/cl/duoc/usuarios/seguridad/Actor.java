package cl.duoc.usuarios.seguridad;

import cl.duoc.usuarios.exception.AccesoDenegadoException;
import cl.duoc.usuarios.model.Rol;

import java.util.Arrays;

/**
 * Quién está haciendo la petición (sale de los encabezados X-Usuario-Id y X-Rol).
 *
 * Simplificación académica: en producción esto vendría de un token firmado (JWT con Spring
 * Security) para que nadie pueda inventar su rol; aquí se confía en lo que envía la app.
 */
public record Actor(Long id, Rol rol) {

    public static Actor desde(Long id, String rol) {
        Rol valido = Rol.desde(rol)
                .orElseThrow(() -> new AccesoDenegadoException("Rol no reconocido: " + rol));
        return new Actor(id, valido);
    }

    public boolean es(Rol... roles) {
        return Arrays.asList(roles).contains(rol);
    }

    /** Lanza 403 si el actor no tiene ninguno de los roles indicados. */
    public void exigir(Rol... roles) {
        if (!es(roles)) {
            throw new AccesoDenegadoException("No tienes permisos para realizar esta acción");
        }
    }

    /** Lanza 403 si no es el mismo usuario (los datos personales solo los cambia su dueño). */
    public void exigirQueSea(Long idUsuario) {
        if (!id.equals(idUsuario)) {
            throw new AccesoDenegadoException("Solo puedes modificar tu propia cuenta");
        }
    }
}
