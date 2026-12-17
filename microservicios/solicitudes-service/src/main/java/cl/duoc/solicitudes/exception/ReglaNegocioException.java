package cl.duoc.solicitudes.exception;

/**
 * Se lanza cuando los datos son válidos en formato pero rompen una regla del negocio
 * (por ejemplo, modificar una solicitud Cerrada). El manejador global la convierte en 409.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
