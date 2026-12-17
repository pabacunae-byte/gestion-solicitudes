package cl.duoc.solicitudes.service;

import cl.duoc.solicitudes.dto.AsignacionRequest;
import cl.duoc.solicitudes.dto.SolicitudRequest;
import cl.duoc.solicitudes.dto.SolicitudResponse;
import cl.duoc.solicitudes.exception.AccesoDenegadoException;
import cl.duoc.solicitudes.exception.RecursoNoEncontradoException;
import cl.duoc.solicitudes.exception.ReglaNegocioException;
import cl.duoc.solicitudes.model.EstadoSolicitud;
import cl.duoc.solicitudes.model.Rol;
import cl.duoc.solicitudes.model.Solicitud;
import cl.duoc.solicitudes.repository.SolicitudRepository;
import cl.duoc.solicitudes.seguridad.Actor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Lógica de negocio de las solicitudes y permisos de cada rol.
 *
 * | Acción              | SOLICITANTE              | TECNICO              | SUPERVISOR | ADMIN |
 * |---------------------|--------------------------|----------------------|------------|-------|
 * | Ver                 | las suyas                | las asignadas        | todas      | todas |
 * | Crear               | sí                       | no                   | no         | no    |
 * | Editar contenido    | las suyas, si "Recibida" | no                   | no         | no    |
 * | Cambiar estado      | no                       | asignadas, sin cerrar| sí         | sí    |
 * | Asignar técnico     | no                       | no                   | sí         | sí    |
 * | Eliminar            | las suyas, si "Recibida" | no                   | no         | sí    |
 */
@Service
public class SolicitudService {

    private final SolicitudRepository repositorio;

    // Inyección por constructor: Spring entrega el repositorio automáticamente.
    public SolicitudService(SolicitudRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Lo que ve cada rol en su lista (las más nuevas primero). */
    @Transactional(readOnly = true)
    public List<SolicitudResponse> listar(Actor actor) {
        List<Solicitud> solicitudes = switch (actor.rol()) {
            case SOLICITANTE -> repositorio.findByUsuarioIdOrderByIdDesc(actor.id());
            case TECNICO -> repositorio.findByTecnicoIdOrderByIdDesc(actor.id());
            case SUPERVISOR, ADMIN -> repositorio.findAllByOrderByIdDesc();
        };
        return solicitudes.stream().map(SolicitudResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public SolicitudResponse obtener(Actor actor, Long id) {
        Solicitud solicitud = buscar(id);
        if (!puedeVer(actor, solicitud)) {
            throw new AccesoDenegadoException("No tienes acceso a esta solicitud");
        }
        return SolicitudResponse.desde(solicitud);
    }

    /** Crea una solicitud: siempre parte en estado "Recibida", sin técnico y con un código nuevo. */
    @Transactional
    public SolicitudResponse crear(Actor actor, SolicitudRequest datos) {
        actor.exigir(Rol.SOLICITANTE);
        LocalDateTime ahora = LocalDateTime.now();

        Solicitud nueva = new Solicitud();
        nueva.setCodigo(generarCodigoUnico());
        copiarContenido(datos, nueva);
        nueva.setEstado(EstadoSolicitud.RECIBIDA);
        nueva.setUsuarioId(actor.id());
        nueva.setSolicitanteNombre(textoOpcional(datos.solicitanteNombre()));
        nueva.setFechaCreacion(ahora);
        nueva.setFechaActualizacion(ahora);

        return SolicitudResponse.desde(repositorio.save(nueva));
    }

    /** El solicitante corrige su solicitud mientras nadie la ha empezado a atender ("Recibida"). */
    @Transactional
    public SolicitudResponse actualizar(Actor actor, Long id, SolicitudRequest datos) {
        Solicitud existente = buscar(id);
        exigirDuenoEnRecibida(actor, existente, "editar");

        copiarContenido(datos, existente);
        existente.setFechaActualizacion(LocalDateTime.now());
        return SolicitudResponse.desde(repositorio.save(existente));
    }

    /**
     * Cambia el estado. Reglas:
     *  - el estado debe existir y una solicitud "Cerrada" ya no cambia;
     *  - el técnico solo mueve las que tiene asignadas y no puede cerrarlas (eso lo hace el supervisor).
     */
    @Transactional
    public SolicitudResponse cambiarEstado(Actor actor, Long id, String estadoNuevo) {
        actor.exigir(Rol.TECNICO, Rol.SUPERVISOR, Rol.ADMIN);
        Solicitud existente = buscar(id);

        if (actor.es(Rol.TECNICO)) {
            if (!actor.id().equals(existente.getTecnicoId())) {
                throw new AccesoDenegadoException("Solo puedes cambiar el estado de las solicitudes que tienes asignadas");
            }
            if (EstadoSolicitud.CERRADA.equals(estadoNuevo)) {
                throw new AccesoDenegadoException("Solo un supervisor puede cerrar una solicitud");
            }
        }
        if (EstadoSolicitud.CERRADA.equals(existente.getEstado())) {
            throw new ReglaNegocioException("Una solicitud cerrada no se puede modificar");
        }
        if (!EstadoSolicitud.esValido(estadoNuevo)) {
            throw new ReglaNegocioException("Estado no válido: " + estadoNuevo);
        }

        existente.setEstado(estadoNuevo);
        existente.setFechaActualizacion(LocalDateTime.now());
        return SolicitudResponse.desde(repositorio.save(existente));
    }

    /** El supervisor (o admin) asigna o reasigna el técnico responsable. */
    @Transactional
    public SolicitudResponse asignarTecnico(Actor actor, Long id, AsignacionRequest datos) {
        actor.exigir(Rol.SUPERVISOR, Rol.ADMIN);
        Solicitud existente = buscar(id);
        if (EstadoSolicitud.CERRADA.equals(existente.getEstado())) {
            throw new ReglaNegocioException("Una solicitud cerrada no se puede reasignar");
        }

        existente.setTecnicoId(datos.tecnicoId());
        existente.setTecnicoNombre(datos.tecnicoNombre().trim());
        existente.setFechaActualizacion(LocalDateTime.now());
        return SolicitudResponse.desde(repositorio.save(existente));
    }

    /** El admin elimina cualquiera; el solicitante solo las suyas que siguen en "Recibida". */
    @Transactional
    public void eliminar(Actor actor, Long id) {
        Solicitud existente = buscar(id);
        if (!actor.es(Rol.ADMIN)) {
            exigirDuenoEnRecibida(actor, existente, "eliminar");
        }
        repositorio.delete(existente);
    }

    // ------------------------------------------------------------------ apoyo

    private boolean puedeVer(Actor actor, Solicitud s) {
        return switch (actor.rol()) {
            case SOLICITANTE -> actor.id().equals(s.getUsuarioId());
            case TECNICO -> actor.id().equals(s.getTecnicoId());
            case SUPERVISOR, ADMIN -> true;
        };
    }

    private void exigirDuenoEnRecibida(Actor actor, Solicitud s, String accion) {
        if (!actor.es(Rol.SOLICITANTE) || !actor.id().equals(s.getUsuarioId())) {
            throw new AccesoDenegadoException("Solo quien creó la solicitud puede " + accion + "la");
        }
        if (!EstadoSolicitud.RECIBIDA.equals(s.getEstado())) {
            throw new ReglaNegocioException("Solo se puede " + accion + " una solicitud en estado Recibida");
        }
    }

    private void copiarContenido(SolicitudRequest datos, Solicitud destino) {
        destino.setTitulo(datos.titulo().trim());
        destino.setDescripcion(datos.descripcion().trim());
        destino.setCategoria(datos.categoria());
        destino.setServicio(datos.servicio());
        destino.setEvidenciaUri(datos.evidenciaUri());
        destino.setLatitud(datos.latitud());
        destino.setLongitud(datos.longitud());
    }

    private String textoOpcional(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    private Solicitud buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud con id " + id));
    }

    /** Genera un código tipo REQ-3F9A1C2B y verifica que no esté repetido. */
    private String generarCodigoUnico() {
        String codigo;
        do {
            codigo = "REQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (repositorio.existsByCodigo(codigo));
        return codigo;
    }
}
