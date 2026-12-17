package cl.duoc.usuarios.seguridad;

/**
 * Encabezados HTTP con los que la app identifica a quien hace la petición.
 * La app los agrega solos en cada llamada (interceptor de OkHttp) después del login.
 */
public final class Encabezados {

    public static final String USUARIO_ID = "X-Usuario-Id";
    public static final String ROL = "X-Rol";

    private Encabezados() {
    }
}
