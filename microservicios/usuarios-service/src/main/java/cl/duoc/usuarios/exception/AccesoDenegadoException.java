package cl.duoc.usuarios.exception;

/** El usuario existe, pero su rol no le permite hacer esa acción → 403. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
