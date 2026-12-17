package cl.duoc.usuarios.exception;

/**
 * Dato con formato correcto pero que rompe una regla del negocio
 * (rol inexistente, clave actual incorrecta, código vencido...) → 409.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
