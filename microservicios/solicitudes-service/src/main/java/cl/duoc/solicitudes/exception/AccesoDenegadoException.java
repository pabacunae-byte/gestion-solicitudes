package cl.duoc.solicitudes.exception;

/** El rol de quien hace la petición no le permite esa acción → 403. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
