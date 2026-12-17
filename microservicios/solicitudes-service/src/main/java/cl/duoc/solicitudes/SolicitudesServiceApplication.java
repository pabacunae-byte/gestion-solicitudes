package cl.duoc.solicitudes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del microservicio de solicitudes.
 * Expone el CRUD de solicitudes en http://localhost:8081/api/solicitudes
 */
@SpringBootApplication
public class SolicitudesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SolicitudesServiceApplication.class, args);
    }
}
