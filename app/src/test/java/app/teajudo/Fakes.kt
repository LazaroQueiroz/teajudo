package app.teajudo

import app.teajudo.data.AuthRepository
import app.teajudo.data.ChatRepository
import app.teajudo.data.FeedRepository
import app.teajudo.data.PlaceRepository
import app.teajudo.data.ProfessionalRepository
import app.teajudo.model.AppError
import app.teajudo.model.Author
import app.teajudo.model.Chat
import app.teajudo.model.ChatKind
import app.teajudo.model.Comment
import app.teajudo.model.Message
import app.teajudo.model.Page
import app.teajudo.model.Place
import app.teajudo.model.Post
import app.teajudo.model.Professional
import app.teajudo.model.ProfessionalStatus
import app.teajudo.model.ReportTarget
import app.teajudo.model.Role
import app.teajudo.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** viewModelScope usa o Main; o teste compartilha o mesmo relógio virtual. */
@OptIn(ExperimentalCoroutinesApi::class)
fun vmTest(body: suspend TestScope.() -> Unit) {
    val dispatcher = UnconfinedTestDispatcher()
    Dispatchers.setMain(dispatcher)
    try {
        runTest(dispatcher) { body() }
    } finally {
        Dispatchers.resetMain()
    }
}

val author = Author("u2", "Laura Mendes", "Pedagoga", verified = true)
fun post(id: String, title: String = "Título $id", liked: Boolean = false) =
    Post(id, author, title, "Texto", "2026-12-01T10:00:00Z", likeCount = 1, commentCount = 0, liked = liked, saved = false)

fun user(status: ProfessionalStatus = ProfessionalStatus.NONE) =
    User("u1", "Ana", "Mãe", "ana@b.com", Role.FAMILY, status, notifications = true)

/** Cada chamada registra o nome e falha se [error] estiver preenchido. */
open class Fake {
    var error: String? = null
    val calls = mutableListOf<String>()
    fun called(name: String) {
        calls += name
        error?.let { throw AppError(it) }
    }
}

class FakeAuth(current: User? = user()) : Fake(), AuthRepository {
    override val user = MutableStateFlow(current)
    override suspend fun register(name: String, occupation: String, email: String, password: String, role: Role) = called("register $email")
    override suspend fun login(email: String, password: String) = called("login $email")
    override suspend fun logout() = called("logout")
    override suspend fun refreshMe() = called("me")
    override suspend fun setNotifications(enabled: Boolean) = called("notifications $enabled")
    override suspend fun registerProfessional(specialty: String, council: String, registry: String) {
        called("professional $specialty $council $registry")
        user.value = user.value?.copy(professionalStatus = ProfessionalStatus.PENDING)
    }
    override suspend fun deleteAccount(password: String) = called("delete")
    override suspend fun report(target: ReportTarget, id: String, reason: String) = called("report $target $id $reason")
    override suspend fun block(userId: String) = called("block $userId")
}

class FakeFeed : Fake(), FeedRepository {
    override val posts = MutableStateFlow(listOf<Post>())
    var server = listOf(post("1", "Rotina"), post("2", "Crises"))

    override suspend fun refresh(): String? {
        called("refresh")
        posts.value = server
        return null
    }
    override suspend fun more(cursor: String): String? = null
    override suspend fun search(query: String, cursor: String?): Page<Post> {
        called("search $query")
        return Page(server)
    }
    override suspend fun saved(cursor: String?) = Page(server.filter { it.saved })
    override suspend fun post(id: String): Post {
        called("post $id")
        return server.first { it.id == id }
    }
    override suspend fun comments(postId: String, cursor: String?) = Page<Comment>(emptyList())
    override suspend fun comment(postId: String, text: String): Comment {
        called("comment $text")
        return Comment("c1", author, text, "2026-12-01T10:00:00Z")
    }
    override suspend fun toggleLike(post: Post): Post {
        called("like ${post.id}")
        return post.copy(liked = !post.liked, likeCount = post.likeCount + 1)
    }
    override suspend fun toggleSave(post: Post) = post.copy(saved = !post.saved)
    override suspend fun publish(title: String, body: String) = called("publish $title")
}

class FakeChats(vararg initial: Chat) : Fake(), ChatRepository {
    override val chats = MutableStateFlow(initial.toList())
    val history = MutableStateFlow(listOf<Message>())
    val sentIds = mutableListOf<String>()

    override suspend fun refresh() = called("chats")
    override fun messages(chatId: String) = history
    override suspend fun refreshMessages(chatId: String, reset: Boolean): String? {
        called("messages reset=$reset")
        return null
    }
    override suspend fun olderMessages(chatId: String, cursor: String): String? = null
    override suspend fun send(chatId: String, clientId: String, text: String) {
        sentIds += clientId
        called("send $text")
    }
    override suspend fun openDirect(professionalId: String) = "d1"
    override suspend fun setMembership(chatId: String, joined: Boolean) {
        called("membership $joined")
        chats.value = chats.value.map { if (it.id == chatId) it.copy(joined = joined) else it }
    }
}

fun group(joined: Boolean) = Chat("g1", ChatKind.GROUP, "Pais Atípicos - PB", joined, unreadCount = 0)

class FakePlaces(private val server: List<Place>) : Fake(), PlaceRepository {
    override val places = MutableStateFlow(listOf<Place>())
    override suspend fun refresh() {
        called("places")
        places.value = server
    }
}

class FakeProfessionals : Fake(), ProfessionalRepository {
    override suspend fun all() = listOf(Professional("p1", "Helena Prado", "Pediatra", true, emptyList()))
    override suspend fun get(id: String) = all().first { it.id == id }
}
