package cl.duoc.usuarios.exception;

/**
 * Correo o clave incorrectos → 401.
 * Se usa el mismo mensaje para ambos casos para no revelar qué correos están registrados.
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
