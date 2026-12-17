package cl.duoc.solicitudes.seguridad;

import cl.duoc.solicitudes.exception.AccesoDenegadoException;
import cl.duoc.solicitudes.model.Rol;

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

    /** Supervisor y admin gestionan TODAS las solicitudes. */
    public boolean esGestor() {
        return es(Rol.SUPERVISOR, Rol.ADMIN);
    }

    public void exigir(Rol... roles) {
        if (!es(roles)) {
            throw new AccesoDenegadoException("No tienes permisos para realizar esta acción");
        }
    }
}
