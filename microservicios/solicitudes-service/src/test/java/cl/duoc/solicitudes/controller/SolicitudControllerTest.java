package cl.duoc.solicitudes.controller;

import cl.duoc.solicitudes.dto.SolicitudResponse;
import cl.duoc.solicitudes.exception.AccesoDenegadoException;
import cl.duoc.solicitudes.exception.RecursoNoEncontradoException;
import cl.duoc.solicitudes.exception.ReglaNegocioException;
import cl.duoc.solicitudes.model.Rol;
import cl.duoc.solicitudes.seguridad.Actor;
import cl.duoc.solicitudes.service.SolicitudService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la capa web: levanta solo el controlador (sin base de datos) y simula
 * peticiones HTTP con MockMvc. El servicio es un mock.
 */
@WebMvcTest(SolicitudController.class)
class SolicitudControllerTest {

    private static final Actor ALUMNO = new Actor(1L, Rol.SOLICITANTE);
    private static final Actor SUPERVISOR = new Actor(3L, Rol.SUPERVISOR);

    @Autowired
    private MockMvc mvc;

    @MockBean
    private SolicitudService servicio;

    private SolicitudResponse respuesta(String estado) {
        return new SolicitudResponse(1L, "REQ-ABC12345", "Sitio caído", "El sitio no carga desde ayer",
                "Incidente técnico", "Sitio web corporativo", estado, null, -33.4, -70.6,
                1L, "Alumno Demo", 2L, "Técnico Demo", "01/11/2026 10:00", "01/11/2026 10:00");
    }

    private static final String JSON_VALIDO = """
            {"titulo":"Sitio caído","descripcion":"El sitio no carga desde ayer",
             "categoria":"Incidente técnico","servicio":"Sitio web corporativo",
             "latitud":-33.4,"longitud":-70.6,"solicitanteNombre":"Alumno Demo"}
            """;

    @Test
    void sinEncabezadosResponde401() throws Exception {
        mvc.perform(get("/api/solicitudes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarSegunElRolResponde200() throws Exception {
        when(servicio.listar(ALUMNO)).thenReturn(List.of(respuesta("Recibida")));

        mvc.perform(get("/api/solicitudes").header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("REQ-ABC12345"))
                .andExpect(jsonPath("$[0].tecnicoNombre").value("Técnico Demo"));
    }

    @Test
    void conUnRolInventadoResponde403() throws Exception {
        mvc.perform(get("/api/solicitudes").header("X-Usuario-Id", "1").header("X-Rol", "HACKER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void obtenerInexistenteResponde404() throws Exception {
        when(servicio.obtener(ALUMNO, 99L)).thenThrow(new RecursoNoEncontradoException("No existe la solicitud con id 99"));

        mvc.perform(get("/api/solicitudes/99").header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe la solicitud con id 99"));
    }

    @Test
    void crearValidoResponde201() throws Exception {
        when(servicio.crear(eq(ALUMNO), any())).thenReturn(respuesta("Recibida"));

        mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("Recibida"));
    }

    @Test
    void crearConTituloCortoResponde400SinLlamarAlServicio() throws Exception {
        mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content(JSON_VALIDO.replace("Sitio caído", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.titulo").exists());
        verify(servicio, never()).crear(any(), any());
    }

    @Test
    void crearConLatitudFueraDeRangoResponde400() throws Exception {
        mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE")
                        .content(JSON_VALIDO.replace("-33.4", "-120")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.latitud").exists());
    }

    @Test
    void crearComoTecnicoResponde403() throws Exception {
        when(servicio.crear(any(), any())).thenThrow(new AccesoDenegadoException("No tienes permisos"));

        mvc.perform(post("/api/solicitudes").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "2").header("X-Rol", "TECNICO")
                        .content(JSON_VALIDO))
                .andExpect(status().isForbidden());
    }

    @Test
    void cambiarEstadoResponde200() throws Exception {
        when(servicio.cambiarEstado(SUPERVISOR, 1L, "Cerrada")).thenReturn(respuesta("Cerrada"));

        mvc.perform(patch("/api/solicitudes/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR")
                        .content("{\"estado\":\"Cerrada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cerrada"));
    }

    @Test
    void cambiarEstadoDeUnaCerradaResponde409() throws Exception {
        when(servicio.cambiarEstado(any(), any(), any()))
                .thenThrow(new ReglaNegocioException("Una solicitud cerrada no se puede modificar"));

        mvc.perform(patch("/api/solicitudes/1/estado").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR")
                        .content("{\"estado\":\"En proceso\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void asignarSinTecnicoResponde400() throws Exception {
        mvc.perform(patch("/api/solicitudes/1/asignacion").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR")
                        .content("{\"tecnicoNombre\":\"Técnico Demo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.tecnicoId").exists());
    }

    @Test
    void asignarResponde200() throws Exception {
        when(servicio.asignarTecnico(eq(SUPERVISOR), eq(1L), any())).thenReturn(respuesta("Recibida"));

        mvc.perform(patch("/api/solicitudes/1/asignacion").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR")
                        .content("{\"tecnicoId\":2,\"tecnicoNombre\":\"Técnico Demo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tecnicoId").value(2));
    }

    @Test
    void eliminarResponde204() throws Exception {
        mvc.perform(delete("/api/solicitudes/1").header("X-Usuario-Id", "1").header("X-Rol", "SOLICITANTE"))
                .andExpect(status().isNoContent());
        verify(servicio).eliminar(ALUMNO, 1L);
    }

    @Test
    void eliminarSinPermisoResponde403() throws Exception {
        doThrow(new AccesoDenegadoException("No tienes permisos")).when(servicio).eliminar(SUPERVISOR, 1L);

        mvc.perform(delete("/api/solicitudes/1").header("X-Usuario-Id", "3").header("X-Rol", "SUPERVISOR"))
                .andExpect(status().isForbidden());
    }
}
