package app.teajudo.data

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
)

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

/** [x]/[y] são a posição do marcador no mapa ilustrado, de 0 a 1. */
data class Place(
    val id: Int,
    val name: String,
    val type: PlaceType,
    val distanceKm: Double,
    val rating: Int,
    val description: String,
    val phone: String,
    val lat: Double,
    val lng: Double,
    val x: Float,
    val y: Float,
)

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
