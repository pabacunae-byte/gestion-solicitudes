package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.ActualizarPerfilRequest;
import cl.duoc.usuarios.dto.CambiarClaveRequest;
import cl.duoc.usuarios.dto.CambiarRolRequest;
import cl.duoc.usuarios.dto.RegistroRequest;
import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.seguridad.Actor;
import cl.duoc.usuarios.seguridad.Encabezados;
import cl.duoc.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Usuarios. Salvo el registro, todos piden los encabezados X-Usuario-Id y X-Rol
 * (quién hace la petición) para aplicar los permisos de cada rol.
 *
 *  POST   /api/usuarios               → registro (201 / 400 / 409)             público
 *  GET    /api/usuarios?rol=TECNICO   → lista (200 / 403)                       SUPERVISOR, ADMIN
 *  GET    /api/usuarios/{id}          → ficha (200 / 403 / 404)                 dueño, SUPERVISOR, ADMIN
 *  PUT    /api/usuarios/{id}/perfil   → cambia nombre y correo (200 / 403 / 409) solo el dueño
 *  PUT    /api/usuarios/{id}/clave    → cambia la clave (204 / 403 / 409)       solo el dueño
 *  PUT    /api/usuarios/{id}/rol      → cambia el rol (200 / 403 / 409)         ADMIN
 *  DELETE /api/usuarios/{id}          → elimina la cuenta (204 / 403 / 404)     ADMIN
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrar(datos));
    }

    @GetMapping
    public List<UsuarioResponse> listar(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @RequestParam(name = "rol", required = false) String filtroRol) {
        return servicio.listar(Actor.desde(actorId, rol), filtroRol);
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtener(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id) {
        return servicio.obtener(Actor.desde(actorId, rol), id);
    }

    @PutMapping("/{id}/perfil")
    public UsuarioResponse actualizarPerfil(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody ActualizarPerfilRequest datos) {
        return servicio.actualizarPerfil(Actor.desde(actorId, rol), id, datos);
    }

    @PutMapping("/{id}/clave")
    public ResponseEntity<Void> cambiarClave(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody CambiarClaveRequest datos) {
        servicio.cambiarClave(Actor.desde(actorId, rol), id, datos);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/rol")
    public UsuarioResponse cambiarRol(
            @RequestHeader(Encabezados.USUARIO_ID) Long actorId,
            @RequestHeader(Encabezados.ROL) String rol,
            @PathVariable Long id,
            @Valid @RequestBody CambiarRolRequest datos) {
        return servicio.cambiarRol(Actor.desde(actorId, rol), id, datos.rol());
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
