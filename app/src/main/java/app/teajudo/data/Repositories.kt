package app.teajudo.data

import app.teajudo.model.Chat
import app.teajudo.model.Comment
import app.teajudo.model.Message
import app.teajudo.model.Page
import app.teajudo.model.Place
import app.teajudo.model.Post
import app.teajudo.model.Professional
import app.teajudo.model.ReportTarget
import app.teajudo.model.Role
import app.teajudo.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Conta, sessão e segurança. Falhas saem como [app.teajudo.model.AppError]. */
interface AuthRepository {
    /** null quando não há sessão. */
    val user: StateFlow<User?>
    suspend fun register(name: String, occupation: String, email: String, password: String, role: Role)
    suspend fun login(email: String, password: String)
    suspend fun logout()
    suspend fun refreshMe()
    suspend fun setNotifications(enabled: Boolean)
    /** Envia o registro para verificação; o status volta a "pending". */
    suspend fun registerProfessional(specialty: String, council: String, registry: String)
    suspend fun deleteAccount(password: String)
    suspend fun report(target: ReportTarget, id: String, reason: String)
    suspend fun block(userId: String)
}

interface FeedRepository {
    /** Publicações em cache, mais novas primeiro. */
    val posts: Flow<List<Post>>
    /** Troca o cache pela primeira página e devolve o cursor da próxima. */
    suspend fun refresh(): String?
    suspend fun more(cursor: String): String?
    suspend fun search(query: String, cursor: String?): Page<Post>
    suspend fun saved(cursor: String?): Page<Post>
    suspend fun post(id: String): Post
    suspend fun comments(postId: String, cursor: String?): Page<Comment>
    suspend fun comment(postId: String, text: String): Comment
    /** Devolvem a publicação já alterada. */
    suspend fun toggleLike(post: Post): Post
    suspend fun toggleSave(post: Post): Post
    suspend fun publish(title: String, body: String)
}

interface ChatRepository {
    val chats: Flow<List<Chat>>
    suspend fun refresh()
    /** Em ordem cronológica. */
    fun messages(chatId: String): Flow<List<Message>>
    /** Busca as mais novas e marca como lidas; [reset] descarta o que havia em cache. */
    suspend fun refreshMessages(chatId: String, reset: Boolean): String?
    suspend fun olderMessages(chatId: String, cursor: String): String?
    suspend fun send(chatId: String, clientId: String, text: String)
    /** Devolve o id da conversa direta. */
    suspend fun openDirect(professionalId: String): String
    suspend fun setMembership(chatId: String, joined: Boolean)
}

interface PlaceRepository {
    val places: Flow<List<Place>>
    suspend fun refresh()
}

interface ProfessionalRepository {
    suspend fun all(): List<Professional>
    suspend fun get(id: String): Professional
}
