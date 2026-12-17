package cl.duoc.solicitudes.controller;

import cl.duoc.solicitudes.dto.AsignacionRequest;
import cl.duoc.solicitudes.dto.CambioEstadoRequest;
import cl.duoc.solicitudes.dto.SolicitudRequest;
import cl.duoc.solicitudes.dto.SolicitudResponse;
import cl.duoc.solicitudes.seguridad.Actor;
import cl.duoc.solicitudes.seguridad.Encabezados;
import cl.duoc.solicitudes.service.SolicitudService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints REST de solicitudes. Todos piden los encabezados X-Usuario-Id y X-Rol:
 * el servidor decide qué puede ver y hacer cada rol (ver la tabla en SolicitudService).
 *
 *  GET    /api/solicitudes                 → lista según el rol (200)
 *  GET    /api/solicitudes/{id}            → una solicitud (200 / 403 / 404)
 *  POST   /api/solicitudes                 → crea (201 / 400 / 403)
 *  PUT    /api/solicitudes/{id}            → edita el contenido (200 / 400 / 403 / 404 / 409)
 *  PATCH  /api/solicitudes/{id}/estado     → cambia el estado (200 / 403 / 404 / 409)
 *  PATCH  /api/solicitudes/{id}/asignacion → asigna un técnico (200 / 403 / 404 / 409)
 *  DELETE /api/solicitudes/{id}            → elimina (204 / 403 / 404 / 409)
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private final SolicitudService servicio;

    public SolicitudController(SolicitudService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<SolicitudResponse> listar(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol) {
        return servicio.listar(Actor.desde(actorId, rol));
    }

    @GetMapping("/{id}")
    public SolicitudResponse obtener(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id) {
        return servicio.obtener(Actor.desde(actorId, rol), id);
    }

    @PostMapping
    public ResponseEntity<SolicitudResponse> crear(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @Valid @RequestBody SolicitudRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.crear(Actor.desde(actorId, rol), datos));
    }

    @PutMapping("/{id}")
    public SolicitudResponse actualizar(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody SolicitudRequest datos) {
        return servicio.actualizar(Actor.desde(actorId, rol), id, datos);
    }

    @PatchMapping("/{id}/estado")
    public SolicitudResponse cambiarEstado(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoRequest datos) {
        return servicio.cambiarEstado(Actor.desde(actorId, rol), id, datos.estado());
    }

    @PatchMapping("/{id}/asignacion")
    public SolicitudResponse asignar(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody AsignacionRequest datos) {
        return servicio.asignarTecnico(Actor.desde(actorId, rol), id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id) {
        servicio.eliminar(Actor.desde(actorId, rol), id);
        return ResponseEntity.noContent().build();
    }
}
