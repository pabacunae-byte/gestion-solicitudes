package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.UsuarioResponse;
import cl.duoc.usuarios.exception.AccesoDenegadoException;
import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.seguridad.Actor;
import cl.duoc.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de los endpoints que exigen saber quién hace la petición (encabezados X-Usuario-Id y X-Rol). */
@WebMvcTest({AuthController.class, UsuarioController.class})
class UsuarioControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UsuarioService servicio;

    @Test
    void sinEncabezadosResponde401() throws Exception {
        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void listarTecnicosComoSupervisorResponde200() throws Exception {
        when(servicio.listar(new Actor(3L, Rol.SUPERVISOR), "TECNICO"))
                .thenReturn(List.of(new UsuarioResponse(2L, "Técnico Demo", "tecnico@demo.cl", "TECNICO")));

        mvc.perform(get("/api/usuarios").param("rol", "TECNICO")
                        .header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rol").value("TECNICO"));
    }

    @Test
    void sinPermisoResponde403() throws Exception {
        when(servicio.listar(any(), any())).thenThrow(new AccesoDenegadoException("No tienes permisos"));

        mvc.perform(get("/api/usuarios").header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void conUnRolInventadoResponde403() throws Exception {
        mvc.perform(get("/api/usuarios").header("X-Usuario-Id", "1").header("X-Rol", "HACKER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void actualizarPerfilResponde200() throws Exception {
        when(servicio.actualizarPerfil(eq(new Actor(1L, Rol.SOLICITANTE)), eq(1L), any()))
                .thenReturn(new UsuarioResponse(1L, "Ana Soto", "ana@demo.cl", "SOLICITANTE"));

        mvc.perform(put("/api/usuarios/1/perfil").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content("{\"nombre\":\"Ana Soto\",\"correo\":\"ana@demo.cl\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana Soto"));
    }

    @Test
    void actualizarPerfilConNombreVacioResponde400() throws Exception {
        mvc.perform(put("/api/usuarios/1/perfil").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content("{\"nombre\":\"\",\"correo\":\"ana@demo.cl\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists());
    }

    @Test
    void cambiarClaveResponde204() throws Exception {
        mvc.perform(put("/api/usuarios/1/clave").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content("{\"claveActual\":\"demo123\",\"claveNueva\":\"nueva123\"}"))
                .andExpect(status().isNoContent());
        verify(servicio).cambiarClave(eq(new Actor(1L, Rol.SOLICITANTE)), eq(1L), any());
    }

    @Test
    void cambiarRolComoAdminResponde200() throws Exception {
        when(servicio.cambiarRol(new Actor(4L, Rol.ADMIN), 1L, "TECNICO"))
                .thenReturn(new UsuarioResponse(1L, "Alumno Demo", "alumno@demo.cl", "TECNICO"));

        mvc.perform(put("/api/usuarios/1/rol").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "4").header("X-Rol", "ADMIN")
                        .content("{\"rol\":\"TECNICO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("TECNICO"));
    }

    @Test
    void eliminarComoSupervisorResponde403() throws Exception {
        doThrow(new AccesoDenegadoException("No tienes permisos"))
                .when(servicio).eliminar(new Actor(3L, Rol.SUPERVISOR), 1L);

        mvc.perform(delete("/api/usuarios/1").header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR"))
                .andExpect(status().isForbidden());
    }

    @Test
    void eliminarComoAdminResponde204() throws Exception {
        mvc.perform(delete("/api/usuarios/1").header("X-Usuario-Id", "4").header("X-Rol", "ADMIN"))
                .andExpect(status().isNoContent());
        verify(servicio).eliminar(new Actor(4L, Rol.ADMIN), 1L);
    }
}
