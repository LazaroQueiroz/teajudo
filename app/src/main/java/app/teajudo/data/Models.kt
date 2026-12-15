package app.teajudo.data

import kotlin.math.cos
import kotlin.math.sqrt

enum class Role(val label: String) { FAMILIA("Pai/mãe/tutor"), PROFISSIONAL("Profissional") }

data class User(
    val name: String,
    val funcao: String,
    val email: String,
    val password: String,
    val role: Role,
    val premium: Boolean = false,
)

data class Post(
    val id: Int,
    val author: String,
    val authorRole: String,
    val title: String,
    val body: String,
    val likes: Int,
    val liked: Boolean = false,
    val saved: Boolean = false,
    val comments: List<Comment> = emptyList(),
)

data class Comment(val author: String, val text: String)

data class Message(val author: String, val text: String, val time: String, val mine: Boolean)

/** Uma conversa: comunidade (grupo de famílias) ou chat específico com um profissional. */
data class Chat(
    val id: Int,
    val name: String,
    val especifico: Boolean,
    val messages: List<Message>,
    val professionalId: Int? = null,
    val unread: Int = 0,
)

enum class PlaceType(val label: String) { ONG("ONGs"), CLINICA("Clínicas"), ESCOLA("Escolas") }

data class Place(
    val id: Int,
    val name: String,
    val type: PlaceType,
    val description: String,
    val address: String,
    val phone: String?,
    val lat: Double,
    val lng: Double,
) {
    /** Distância em linha reta até o centro de Campina Grande. */
    // shortcut: ponto de referência fixo; usar o GPS quando os locais forem reais.
    val distanceKm: Double get() {
        val dLat = Math.toRadians(lat - CENTER_LAT)
        val dLng = Math.toRadians(lng - CENTER_LNG) * cos(Math.toRadians(CENTER_LAT))
        return 6371.0 * sqrt(dLat * dLat + dLng * dLng)
    }
}

const val CENTER_LAT = -7.2197
const val CENTER_LNG = -35.8815

data class Product(val id: Int, val title: String, val description: String, val price: Double)

data class Professional(
    val id: Int,
    val name: String,
    val specialty: String,
    val rating: Int,
    val verified: Boolean,
    val products: List<Product>,
)

const val PREMIUM_PRICE = 15.0
