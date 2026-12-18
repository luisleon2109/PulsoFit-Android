package com.pulsofit.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fechas {
    private val zona: ZoneId get() = ZoneId.systemDefault()
    private val fmtDia: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun hoy(): LocalDate = LocalDate.now(zona)
    fun diaString(d: LocalDate = hoy()): String = d.format(fmtDia)
    fun aDia(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zona).toLocalDate()
    fun aDiaString(millis: Long): String = diaString(aDia(millis))

    private val esLocale = Locale.forLanguageTag("es-ES")
    fun fechaCorta(millis: Long): String =
        DateTimeFormatter.ofPattern("d MMM yyyy", esLocale).format(Instant.ofEpochMilli(millis).atZone(zona))

    fun fechaHora(millis: Long): String =
        DateTimeFormatter.ofPattern("d MMM, HH:mm", esLocale).format(Instant.ofEpochMilli(millis).atZone(zona))

    fun mesAnio(d: LocalDate): String =
        DateTimeFormatter.ofPattern("MMMM yyyy", esLocale).format(d).replaceFirstChar { it.uppercase() }

    fun mmSs(totalSeg: Int): String {
        val t = totalSeg.coerceAtLeast(0)
        return "%02d:%02d".format(t / 60, t % 60)
    }

    fun duracionLarga(totalSeg: Int): String {
        val h = totalSeg / 3600
        val m = (totalSeg % 3600) / 60
        return if (h > 0) "${h} h ${m} min" else "${m} min"
    }
}
