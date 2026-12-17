package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.RecuperacionResponse;
import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.exception.CorreoDuplicadoException;
import cl.duoc.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.usuarios.exception.ReglaNegocioException;
import cl.duoc.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de los endpoints públicos (login, registro y recuperación) con MockMvc y el servicio simulado. */
@WebMvcTest({AuthController.class, UsuarioController.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UsuarioService servicio;

    @Test
    void loginCorrectoResponde200ConElRol() throws Exception {
        when(servicio.login(any())).thenReturn(new UsuarioResponse(1L, "Alumno Demo", "alumno@demo.cl", "SOLICITANTE"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\",\"clave\":\"demo123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.rol").value("SOLICITANTE"));
    }

    @Test
    void loginIncorrectoResponde401() throws Exception {
        when(servicio.login(any())).thenThrow(new CredencialesInvalidasException("Correo o clave incorrectos"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o clave incorrectos"));
    }

    @Test
    void loginConCorreoMalFormadoResponde400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-es-correo\",\"clave\":\"demo123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists());
        verify(servicio, never()).login(any());
    }

    @Test
    void registroCorrectoResponde201() throws Exception {
        when(servicio.registrar(any())).thenReturn(new UsuarioResponse(5L, "Ana", "ana@demo.cl", "SOLICITANTE"));

        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@demo.cl\",\"clave\":\"clave123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void registroConCorreoRepetidoResponde409() throws Exception {
        when(servicio.registrar(any())).thenThrow(new CorreoDuplicadoException("Ese correo ya existe"));

        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"correo\":\"ana@demo.cl\",\"clave\":\"clave123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void recuperarDevuelveElCodigo() throws Exception {
        when(servicio.solicitarRecuperacion("alumno@demo.cl"))
                .thenReturn(new RecuperacionResponse("Código enviado", "123456", 15));

        mvc.perform(post("/api/auth/recuperar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("123456"))
                .andExpect(jsonPath("$.minutosVigencia").value(15));
    }

    @Test
    void restablecerConCodigoMalFormadoResponde400() throws Exception {
        mvc.perform(post("/api/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\",\"codigo\":\"12\",\"claveNueva\":\"nueva123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.codigo").exists());
    }

    @Test
    void restablecerConCodigoVencidoResponde409() throws Exception {
        doThrow(new ReglaNegocioException("El código no es válido o ya venció"))
                .when(servicio).restablecerClave(any());

        mvc.perform(post("/api/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\",\"codigo\":\"123456\",\"claveNueva\":\"nueva123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void restablecerCorrectoResponde200() throws Exception {
        mvc.perform(post("/api/auth/restablecer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"alumno@demo.cl\",\"codigo\":\"123456\",\"claveNueva\":\"nueva123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());
    }
}
