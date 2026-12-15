package app.teajudo.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.Normalizer
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Estado do app em memória, observável pelo Compose.
 * shortcut: nada persiste entre aberturas do app; trocar por Room + API quando houver servidor.
 */
class TeaRepository {
    private val users = mutableStateListOf(*Seed.users.toTypedArray())
    var currentUser by mutableStateOf<User?>(null)
        private set

    val posts = mutableStateListOf(*Seed.posts.toTypedArray())
    val chats = mutableStateListOf(*Seed.chats.toTypedArray())
    val places = Seed.places
    val professionals = Seed.professionals
    val cart = mutableStateListOf<Product>()

    var notifications by mutableStateOf(true)

    // ---- Conta ----

    /** Devolve a mensagem de erro, ou null se o cadastro deu certo (e já entra na conta). */
    fun register(name: String, funcao: String, email: String, password: String, role: Role): String? {
        val mail = email.trim().lowercase()
        return when {
            name.isBlank() -> "Informe seu nome"
            !EMAIL.matches(mail) -> "E-mail inválido"
            password.length < 6 -> "A senha precisa de pelo menos 6 caracteres"
            users.any { it.email == mail } -> "Já existe uma conta com esse e-mail"
            else -> {
                val user = User(name.trim(), funcao.trim(), mail, password, role)
                users += user
                currentUser = user
                null
            }
        }
    }

    fun login(email: String, password: String): String? {
        val user = users.firstOrNull { it.email == email.trim().lowercase() && it.password == password }
            ?: return "E-mail ou senha incorretos"
        currentUser = user
        return null
    }

    fun logout() {
        currentUser = null
        cart.clear()
    }

    fun subscribePremium() {
        val user = currentUser ?: return
        val premium = user.copy(premium = true)
        users[users.indexOf(user)] = premium
        currentUser = premium
    }

    // ---- Feed ----

    fun searchPosts(query: String): List<Post> =
        posts.filter { matches(query, it.title, it.body, it.author, it.authorRole) }
            .sortedByDescending { query.isNotBlank() && matches(query, it.title) }

    private fun matches(query: String, vararg fields: String): Boolean {
        val q = fold(query.trim())
        return fields.any { q in fold(it) }
    }

    fun post(id: Int): Post? = posts.firstOrNull { it.id == id }

    /** Ignora comentários em branco. Devolve true se publicou. */
    fun comment(postId: Int, text: String): Boolean {
        if (post(postId) == null || text.isBlank()) return false
        val author = currentUser?.name ?: "Você"
        updatePost(postId) { it.copy(comments = it.comments + Comment(author, text.trim())) }
        return true
    }

    fun toggleLike(id: Int) = updatePost(id) { it.copy(liked = !it.liked, likes = it.likes + if (it.liked) -1 else 1) }

    fun toggleSave(id: Int) = updatePost(id) { it.copy(saved = !it.saved) }

    private fun updatePost(id: Int, change: (Post) -> Post) {
        val i = posts.indexOfFirst { it.id == id }
        if (i >= 0) posts[i] = change(posts[i])
    }

    // ---- Chats ----

    fun searchChats(query: String, especificos: Boolean): List<Chat> =
        chats.filter { !especificos || it.especifico }
            .filter { matches(query, it.name) }

    fun chat(id: Int): Chat? = chats.firstOrNull { it.id == id }

    fun openChat(id: Int) {
        val i = chats.indexOfFirst { it.id == id }
        if (i >= 0) chats[i] = chats[i].copy(unread = 0)
    }

    /** Ignora mensagens em branco. Devolve true se enviou. */
    fun send(chatId: Int, text: String, now: LocalTime = LocalTime.now()): Boolean {
        val i = chats.indexOfFirst { it.id == chatId }
        if (i < 0 || text.isBlank()) return false
        val author = currentUser?.name ?: "Você"
        val msg = Message(author, text.trim(), now.format(HH_MM), mine = true)
        chats[i] = chats[i].copy(messages = chats[i].messages + msg)
        return true
    }

    // ---- Rede de apoio ----

    fun searchPlaces(type: PlaceType?, query: String, maxKm: Int? = null): List<Place> =
        places.filter { type == null || it.type == type }
            .filter { matches(query, it.name, it.description, it.address) }
            .filter { maxKm == null || it.distanceKm <= maxKm }
            .sortedBy { it.distanceKm }

    fun professional(id: Int): Professional? = professionals.firstOrNull { it.id == id }

    fun product(id: Int): Product? = professionals.flatMap { it.products }.firstOrNull { it.id == id }

    companion object {
        private val EMAIL = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")
        private val HH_MM = DateTimeFormatter.ofPattern("HH:mm")
    }
}

private val ACCENTS = Regex("\\p{Mn}")

/** Minúsculas e sem acentos, um caractere para cada um do original (o destaque usa os mesmos índices). */
fun fold(text: String): String = String(CharArray(text.length) {
    Normalizer.normalize(text[it].toString(), Normalizer.Form.NFD).replace(ACCENTS, "").firstOrNull()?.lowercaseChar() ?: text[it]
})
