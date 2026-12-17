package cl.duoc.solicitudes.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Los 4 roles del sistema (los mismos del microservicio de usuarios).
 * Cada microservicio tiene su copia porque no comparten código ni base de datos.
 */
public enum Rol {
    SOLICITANTE,
    TECNICO,
    SUPERVISOR,
    ADMIN;

    public static Optional<Rol> desde(String texto) {
        if (texto == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(r -> r.name().equalsIgnoreCase(texto.trim()))
                .findFirst();
    }
}
