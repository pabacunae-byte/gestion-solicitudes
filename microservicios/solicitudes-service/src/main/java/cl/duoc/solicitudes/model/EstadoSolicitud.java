package cl.duoc.solicitudes.model;

import java.util.List;

/** Estados válidos de una solicitud (los mismos que muestra la app). */
public final class EstadoSolicitud {

    public static final String RECIBIDA = "Recibida";
    public static final String EN_PROCESO = "En proceso";
    public static final String RESUELTA = "Resuelta";
    public static final String CERRADA = "Cerrada";

    public static final List<String> TODOS = List.of(RECIBIDA, EN_PROCESO, RESUELTA, CERRADA);

    private EstadoSolicitud() {
    }

    public static boolean esValido(String estado) {
        return TODOS.contains(estado);
    }
}
