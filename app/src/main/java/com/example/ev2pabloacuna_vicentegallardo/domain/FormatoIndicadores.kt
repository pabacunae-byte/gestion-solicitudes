package com.example.ev2pabloacuna_vicentegallardo.domain

import java.text.NumberFormat
import java.util.Locale

/*
 * Funciones puras para mostrar los indicadores económicos (sin Android, se prueban con JUnit).
 */

private val LOCALE_CHILE: Locale = Locale.forLanguageTag("es-CL")

/**
 * Formatea el valor según su unidad:
 *  Pesos      → "$39.123,45"
 *  Porcentaje → "0,4%"
 *  Dólar      → "US$ 95.000,00"
 */
fun formatearValorIndicador(valor: Double, unidad: String): String {
    val numero = NumberFormat.getNumberInstance(LOCALE_CHILE).apply {
        minimumFractionDigits = if (unidad.equals("Porcentaje", ignoreCase = true)) 1 else 2
        maximumFractionDigits = 2
    }.format(valor)

    return when {
        unidad.equals("Pesos", ignoreCase = true) -> "\$$numero"
        unidad.equals("Porcentaje", ignoreCase = true) -> "$numero%"
        unidad.equals("Dólar", ignoreCase = true) || unidad.equals("Dolar", ignoreCase = true) -> "US$ $numero"
        else -> numero
    }
}

/** Convierte una fecha ISO de la API ("2026-11-30T03:00:00.000Z") a "30/11/2026". */
fun formatearFechaIso(fechaIso: String?): String {
    if (fechaIso == null || fechaIso.length < 10) return "-"
    val partes = fechaIso.substring(0, 10).split("-")
    if (partes.size != 3) return "-"
    return "${partes[2]}/${partes[1]}/${partes[0]}"
}
