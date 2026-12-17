package cl.duoc.usuarios.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Los 4 roles del sistema y qué puede hacer cada uno:
 *  SOLICITANTE → crea y sigue sus propias solicitudes.
 *  TECNICO     → atiende las solicitudes que le asignan (cambia su estado).
 *  SUPERVISOR  → ve todas las solicitudes, asigna técnicos y puede cerrarlas.
 *  ADMIN       → todo lo del supervisor + administra usuarios y roles.
 */
public enum Rol {
    SOLICITANTE,
    TECNICO,
    SUPERVISOR,
    ADMIN;

    /** Convierte un texto ("tecnico", "ADMIN"...) en Rol, si existe. */
    public static Optional<Rol> desde(String texto) {
        if (texto == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(r -> r.name().equalsIgnoreCase(texto.trim()))
                .findFirst();
    }
}
