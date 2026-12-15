package app.teajudo.model

import java.text.Normalizer
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sqrt

private val ACCENTS = Regex("\\p{Mn}")

/** Minúsculas e sem acentos, um caractere para cada um do original (o destaque usa os mesmos índices). */
fun fold(text: String): String = String(CharArray(text.length) {
    Normalizer.normalize(text[it].toString(), Normalizer.Form.NFD).replace(ACCENTS, "").firstOrNull()?.lowercaseChar() ?: text[it]
})

fun matches(query: String, vararg fields: String): Boolean {
    val q = fold(query.trim())
    return fields.any { q in fold(it) }
}

const val CENTER_LAT = -7.2197
const val CENTER_LNG = -35.8815

/** Distância em linha reta até o centro de Campina Grande. */
// shortcut: ponto de referência fixo; usar o GPS quando a distância precisar ser a do usuário.
val Place.distanceKm: Double get() {
    val dLat = Math.toRadians(lat - CENTER_LAT)
    val dLng = Math.toRadians(lng - CENTER_LNG) * cos(Math.toRadians(CENTER_LAT))
    return 6371.0 * sqrt(dLat * dLat + dLng * dLng)
}

fun filterPlaces(places: List<Place>, type: PlaceType?, query: String, maxKm: Int?): List<Place> =
    places.filter { type == null || it.type == type }
        .filter { matches(query, it.name, it.description, it.address) }
        .filter { maxKm == null || it.distanceKm <= maxKm }
        .sortedBy { it.distanceKm }

/** Aceita "Z" e "+00:00" (Instant.parse do Android só entende o primeiro). */
fun instant(iso: String): Instant? = runCatching { OffsetDateTime.parse(iso).toInstant() }.getOrNull()

/** Hora para o que é de hoje, dia/mês para o resto. */
fun shortTime(iso: String, zone: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): String {
    val time = instant(iso)?.atZone(zone) ?: return ""
    val pattern = if (time.toLocalDate() == now.atZone(zone).toLocalDate()) "HH:mm" else "dd/MM"
    return time.format(DateTimeFormatter.ofPattern(pattern))
}

/** Ordem cronológica; no empate de horário vale o id (numérico hoje: o mais curto é o menor). */
fun <T> oldestFirst(createdAt: (T) -> String, id: (T) -> String): Comparator<T> =
    compareBy<T> { instant(createdAt(it)) }.thenBy { id(it).length }.thenBy { id(it) }
