package com.example.ev2pabloacuna_vicentegallardo.data.remote

import com.example.ev2pabloacuna_vicentegallardo.data.local.toDomain
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.IndicadorDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.SolicitudResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.UsuarioResponseDto
import com.example.ev2pabloacuna_vicentegallardo.data.remote.dto.RecuperacionResponseDto
import com.example.ev2pabloacuna_vicentegallardo.domain.model.CodigoRecuperacion
import com.example.ev2pabloacuna_vicentegallardo.domain.model.DatosSolicitud
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Rol
import com.example.ev2pabloacuna_vicentegallardo.domain.model.Ubicacion
import com.example.ev2pabloacuna_vicentegallardo.util.DatosDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas de las conversiones entre JSON (DTO), Room (entidad) y modelos de la app. */
class RemoteMappersTest {

    private val dtoVacio = SolicitudResponseDto(
        id = null, codigo = null, titulo = null, descripcion = null, categoria = null, servicio = null,
        estado = null, evidenciaUri = null, usuarioId = null, fechaCreacion = null, fechaActualizacion = null
    )

    @Test
    fun dtoAEntidadYModeloConservanLosDatos() {
        val dto = DatosDePrueba.dto(id = 7L, estado = "Resuelta")

        val entidad = dto.toEntity()
        val modelo = dto.toDomain()

        assertEquals(7L, entidad.id)
        assertEquals("Resuelta", entidad.estado)
        assertEquals(-33.4378, entidad.latitud!!, 0.0)
        assertEquals(Ubicacion(-33.4378, -70.6505), modelo.ubicacion)
        assertEquals(modelo, entidad.toDomain())        // ambos caminos dan el mismo modelo
    }

    @Test
    fun siAlServidorLeFaltanCamposSeUsanValoresSeguros() {
        val entidad = dtoVacio.toEntity()
        val modelo = dtoVacio.toDomain()

        assertEquals(0L, entidad.id)
        assertEquals("", entidad.titulo)
        assertEquals("Recibida", entidad.estado)
        assertEquals("Recibida", modelo.estado)
        assertEquals(0L, modelo.usuarioId)
        assertNull(modelo.ubicacion)
        assertNull(modelo.tecnicoId)
        assertNull(entidad.toDomain().ubicacion)
    }

    @Test
    fun conUnaSolaCoordenadaNoHayUbicacion() {
        val soloLatitud = dtoVacio.copy(latitud = -33.0)

        assertNull(soloLatitud.toDomain().ubicacion)
        assertNull(soloLatitud.toEntity().toDomain().ubicacion)
    }

    @Test
    fun datosDelFormularioSeEnvianSinEspacios() {
        val dto = DatosSolicitud(
            titulo = "  Título  ",
            descripcion = " Descripción ",
            categoria = "Consulta",
            servicio = "Soporte técnico",
            evidenciaUri = "content://x",
            ubicacion = Ubicacion(-33.5, -70.6),
            solicitanteNombre = "  Ana  "
        ).toRequestDto()

        assertEquals("Título", dto.titulo)
        assertEquals("Descripción", dto.descripcion)
        assertEquals(-33.5, dto.latitud!!, 0.0)
        assertEquals(-70.6, dto.longitud!!, 0.0)
        assertEquals("Ana", dto.solicitanteNombre)
    }

    @Test
    fun sinUbicacionNiNombreSeEnvianNulos() {
        val dto = DatosSolicitud("Título", "Descripción", "Consulta", "Soporte técnico", null, null, "  ").toRequestDto()

        assertNull(dto.latitud)
        assertNull(dto.longitud)
        assertNull(dto.solicitanteNombre)
    }

    @Test
    fun elRolDelServidorSeConvierteEnElObjetoRol() {
        assertEquals(Rol.Tecnico, UsuarioResponseDto(2L, "T", "t@demo.cl", "TECNICO").toDomain().rol)
        assertEquals(Rol.Administrador, UsuarioResponseDto(4L, "A", "a@demo.cl", "admin").toDomain().rol)
    }

    @Test
    fun usuarioConCamposFaltantesQuedaComoSolicitante() {
        val usuario = UsuarioResponseDto(null, null, null, null).toDomain()

        assertEquals(0L, usuario.id)
        assertEquals(Rol.Solicitante, usuario.rol)       // el rol con menos permisos
    }

    @Test
    fun codigoDeRecuperacionConValoresSeguros() {
        assertEquals(CodigoRecuperacion("123456", 15), RecuperacionResponseDto("ok", "123456", 15).toDomain())
        assertEquals(CodigoRecuperacion("", 0), RecuperacionResponseDto(null, null, null).toDomain())
    }

    @Test
    fun indicadorSinValorSeDescartaYSinNombreUsaElCodigo() {
        assertNull(IndicadorDto("uf", "UF", "Pesos", "2026-11-30T03:00:00.000Z", null).toDomain())

        val sinNombre = IndicadorDto("utm", null, null, null, 68000.0).toDomain()
        assertEquals("utm", sinNombre?.nombre)
        assertEquals("", sinNombre?.unidad)
        assertEquals("-", sinNombre?.fecha)
    }
}
