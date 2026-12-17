package cl.duoc.solicitudes.repository;

import cl.duoc.solicitudes.model.Solicitud;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a la tabla "solicitudes". JpaRepository ya trae save, findById, findAll, deleteById, etc.
 * Los métodos de abajo los implementa Spring Data a partir del nombre (query derivada).
 */
@Repository
public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    /** Supervisor / admin: todas. */
    List<Solicitud> findAllByOrderByIdDesc();

    /** Solicitante: las que creó. */
    List<Solicitud> findByUsuarioIdOrderByIdDesc(Long usuarioId);

    /** Técnico: las que tiene asignadas. */
    List<Solicitud> findByTecnicoIdOrderByIdDesc(Long tecnicoId);

    boolean existsByCodigo(String codigo);
}
