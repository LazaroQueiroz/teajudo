package app.teajudo.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Mesmos nomes do contrato (contract/openapi.yaml): servem de DTO de resposta, sem mapeamento.

@Serializable
enum class Role(val label: String) {
    @SerialName("family") FAMILY("Pai/mãe/tutor"),
    @SerialName("professional") PROFESSIONAL("Profissional"),
}

@Serializable
enum class ProfessionalStatus {
    @SerialName("none") NONE,
    @SerialName("pending") PENDING,
    @SerialName("verified") VERIFIED,
}

@Serializable
data class User(
    val id: String,
    val name: String,
    val occupation: String,
    val email: String,
    val role: Role,
    val professionalStatus: ProfessionalStatus,
    val notifications: Boolean,
)

@Serializable
data class Author(val id: String, val name: String, val occupation: String, val verified: Boolean)

@Serializable
data class Post(
    val id: String,
    val author: Author,
    val title: String,
    val body: String,
    val createdAt: String,
    val likeCount: Int,
    val commentCount: Int,
    val liked: Boolean,
    val saved: Boolean,
)

@Serializable
data class Comment(val id: String, val author: Author, val text: String, val createdAt: String)

@Serializable
data class Message(
    val id: String,
    val clientId: String? = null,
    val sender: Author,
    val text: String,
    val createdAt: String,
    val mine: Boolean,
)

@Serializable
enum class ChatKind {
    @SerialName("group") GROUP,
    @SerialName("direct") DIRECT,
}

@Serializable
data class Chat(
    val id: String,
    val kind: ChatKind,
    val name: String,
    val joined: Boolean,
    val unreadCount: Int,
    val lastMessage: Message? = null,
    val professionalId: String? = null,
)

@Serializable
enum class PlaceType(val label: String) {
    @SerialName("ngo") NGO("ONGs"),
    @SerialName("clinic") CLINIC("Clínicas"),
    @SerialName("school") SCHOOL("Escolas"),
}

@Serializable
data class Place(
    val id: String,
    val name: String,
    val type: PlaceType,
    val description: String,
    val address: String,
    val phone: String? = null,
    val lat: Double,
    val lng: Double,
)

@Serializable
data class Product(val id: String, val title: String, val description: String, val priceCents: Int)

@Serializable
data class Professional(
    val id: String,
    val name: String,
    val specialty: String,
    val verified: Boolean,
    val products: List<Product>,
)

@Serializable
data class Page<T>(val items: List<T>, val nextCursor: String? = null)

enum class ReportTarget { post, comment, message, user }

/** Falha com uma frase em português pronta para mostrar. */
class AppError(override val message: String, val status: Int = 0) : Exception(message)
