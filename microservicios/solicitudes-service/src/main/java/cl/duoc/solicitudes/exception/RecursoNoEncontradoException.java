package cl.duoc.solicitudes.exception;

/** Se lanza cuando se pide una solicitud que no existe. El manejador global la convierte en 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
