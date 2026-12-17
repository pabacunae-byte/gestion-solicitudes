package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.LoginRequest;
import cl.duoc.usuarios.dto.MensajeResponse;
import cl.duoc.usuarios.dto.RecuperacionResponse;
import cl.duoc.usuarios.dto.RecuperarClaveRequest;
import cl.duoc.usuarios.dto.RestablecerClaveRequest;
import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos (no necesitan haber iniciado sesión):
 *  POST /api/auth/login       → 200 con el usuario (incluye su rol) / 401
 *  POST /api/auth/recuperar   → 200 con el código de recuperación (simulación del correo) / 404
 *  POST /api/auth/restablecer → 200 si el código es válido y se cambió la clave / 409
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService servicio;

    public AuthController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest datos) {
        return servicio.login(datos);
    }

    @PostMapping("/recuperar")
    public RecuperacionResponse recuperar(@Valid @RequestBody RecuperarClaveRequest datos) {
        return servicio.solicitarRecuperacion(datos.correo());
    }

    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerClaveRequest datos) {
        servicio.restablecerClave(datos);
        return new MensajeResponse("Clave actualizada. Ya puedes iniciar sesión.");
    }
}
