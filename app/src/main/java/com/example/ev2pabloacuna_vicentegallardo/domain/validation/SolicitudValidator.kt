package com.example.ev2pabloacuna_vicentegallardo.domain.validation

import com.example.ev2pabloacuna_vicentegallardo.domain.model.Catalogos

/**
 * Reglas de validación del formulario de solicitudes.
 * No tiene dependencias de Android ni de Compose: la UI solo muestra lo que esta clase decide,
 * y por eso se puede probar con tests unitarios simples.
 */
object SolicitudValidator {

    const val MIN_TITULO = 5
    const val MAX_TITULO = 60
    const val MIN_DESCRIPCION = 10
    const val MAX_DESCRIPCION = 500

    data class Errores(
        val titulo: String? = null,
        val descripcion: String? = null,
        val categoria: String? = null,
        val servicio: String? = null
    ) {
        val hayErrores: Boolean
            get() = titulo != null || descripcion != null || categoria != null || servicio != null
    }

    fun validar(titulo: String, descripcion: String, categoria: String, servicio: String): Errores {
        val tituloLimpio = titulo.trim()
        val descripcionLimpia = descripcion.trim()

        return Errores(
            titulo = when {
                tituloLimpio.isEmpty() -> "El título es obligatorio"
                tituloLimpio.length < MIN_TITULO -> "Mínimo $MIN_TITULO caracteres"
                tituloLimpio.length > MAX_TITULO -> "Máximo $MAX_TITULO caracteres"
                else -> null
            },
            descripcion = when {
                descripcionLimpia.isEmpty() -> "La descripción es obligatoria"
                descripcionLimpia.length < MIN_DESCRIPCION -> "Mínimo $MIN_DESCRIPCION caracteres"
                descripcionLimpia.length > MAX_DESCRIPCION -> "Máximo $MAX_DESCRIPCION caracteres"
                else -> null
            },
            categoria = when {
                categoria.isBlank() -> "Seleccione una categoría"
                categoria !in Catalogos.categorias -> "Categoría no válida"
                else -> null
            },
            servicio = when {
                servicio.isBlank() -> "Seleccione el servicio relacionado"
                servicio !in Catalogos.servicios -> "Servicio no válido"
                else -> null
            }
        )
    }
}
