package cl.duoc.usuarios.exception;

/** Usuario inexistente → 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
