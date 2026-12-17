package cl.duoc.usuarios.exception;

/** Se intenta registrar un correo que ya existe → 409. */
public class CorreoDuplicadoException extends RuntimeException {

    public CorreoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
