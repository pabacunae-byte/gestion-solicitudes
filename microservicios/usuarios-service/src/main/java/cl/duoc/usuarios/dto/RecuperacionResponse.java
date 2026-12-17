package cl.duoc.usuarios.dto;

/**
 * Respuesta al pedir un código de recuperación.
 *
 * SIMULACIÓN: en un sistema real el código se enviaría por correo y NO viajaría en la respuesta.
 * Como el proyecto no tiene servidor de correo, se devuelve aquí y la app lo muestra como
 * notificación del teléfono (simulando que "llegó el correo").
 */
public record RecuperacionResponse(String mensaje, String codigo, int minutosVigencia) {
}
