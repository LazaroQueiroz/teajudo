package app.teajudo.data

import app.teajudo.data.auth.SessionStore
import app.teajudo.data.local.CacheDao
import app.teajudo.data.local.edit
import app.teajudo.data.local.flow
import app.teajudo.data.local.item
import app.teajudo.data.remote.LoginBody
import app.teajudo.data.remote.NewMessageBody
import app.teajudo.data.remote.NewPostBody
import app.teajudo.data.remote.Network
import app.teajudo.data.remote.NotificationsBody
import app.teajudo.data.remote.OpenChatBody
import app.teajudo.data.remote.PasswordBody
import app.teajudo.data.remote.ProfessionalBody
import app.teajudo.data.remote.ReadBody
import app.teajudo.data.remote.RefreshBody
import app.teajudo.data.remote.RegisterBody
import app.teajudo.data.remote.ReportBody
import app.teajudo.data.remote.Session
import app.teajudo.data.remote.TextBody
import app.teajudo.data.remote.allPages
import app.teajudo.data.remote.call
import app.teajudo.data.remote.done
import app.teajudo.model.AppError
import app.teajudo.model.Chat
import app.teajudo.model.Message
import app.teajudo.model.Place
import app.teajudo.model.Post
import app.teajudo.model.ReportTarget
import app.teajudo.model.Role
import app.teajudo.model.instant
import app.teajudo.model.oldestFirst
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val POST = "post"
private const val CHAT = "chat"
private const val MESSAGE = "message"
private const val PLACE = "place"

/** Versão dos termos aceitos no cadastro. */
const val CONSENT_VERSION = "2026-12"

class DefaultAuthRepository(
    private val net: Network,
    private val store: SessionStore,
    private val dao: CacheDao,
    private val wipeCache: suspend () -> Unit,
    private val appScope: CoroutineScope,
) : AuthRepository {
    override val user = store.user

    override suspend fun register(name: String, occupation: String, email: String, password: String, role: Role) =
        enter(call { net.auth.register(RegisterBody(name, occupation, email, password, role, CONSENT_VERSION, adult = true)) })

    override suspend fun login(email: String, password: String) = enter(call { net.auth.login(LoginBody(email, password)) })

    // Nada de outra conta pode sobrar no cache.
    private suspend fun enter(session: Session) {
        wipeCache()
        withContext(Dispatchers.IO) { store.save(session) }
    }

    override suspend fun logout() {
        val token = store.session.value?.refreshToken ?: return
        store.clear()
        wipeCache()
        // Sai do aparelho mesmo sem rede; a revogação no servidor é por melhor esforço.
        appScope.launch { runCatching { done { net.auth.logout(RefreshBody(token)) } } }
    }

    override suspend fun refreshMe() = store.update(call { net.api.me() })

    override suspend fun setNotifications(enabled: Boolean) =
        store.update(call { net.api.updateMe(NotificationsBody(enabled)) })

    override suspend fun registerProfessional(specialty: String, council: String, registry: String) =
        store.update(call { net.api.registerProfessional(ProfessionalBody(specialty, council, registry)) })

    override suspend fun deleteAccount(password: String) {
        done { net.api.deleteMe(PasswordBody(password)) }
        store.clear()
        wipeCache()
    }

    override suspend fun report(target: ReportTarget, id: String, reason: String) =
        done { net.api.report(ReportBody(target, id, reason)) }

    override suspend fun block(userId: String) {
        done { net.api.block(userId) }
        dao.deleteByAuthor(userId)
    }
}

class DefaultFeedRepository(private val net: Network, private val dao: CacheDao) : FeedRepository {
    override val posts: Flow<List<Post>> = dao.flow<Post>(POST).map { list -> list.sortedWith(oldestFirst<Post>({ it.createdAt }, { it.id }).reversed()) }

    private fun rows(posts: List<Post>) = posts.map { item(POST, it.id, it, author = it.author.id) }

    override suspend fun refresh(): String? {
        val page = call { net.api.posts(null, null) }
        dao.replace(POST, "", rows(page.items))
        return page.nextCursor
    }

    override suspend fun more(cursor: String): String? {
        val page = call { net.api.posts(null, cursor) }
        dao.put(rows(page.items))
        return page.nextCursor
    }

    override suspend fun search(query: String, cursor: String?) = call { net.api.posts(query, cursor) }

    override suspend fun saved(cursor: String?) = call { net.api.saved(cursor) }

    override suspend fun post(id: String): Post {
        val post = call { net.api.post(id) }
        dao.edit<Post>(POST, id) { post }
        return post
    }

    override suspend fun comments(postId: String, cursor: String?) = call { net.api.comments(postId, cursor) }

    override suspend fun comment(postId: String, text: String) = call { net.api.comment(postId, TextBody(text)) }
        .also { dao.edit<Post>(POST, postId) { it.copy(commentCount = it.commentCount + 1) } }

    override suspend fun toggleLike(post: Post): Post {
        done { if (post.liked) net.api.unlike(post.id) else net.api.like(post.id) }
        val changed = post.copy(liked = !post.liked, likeCount = post.likeCount + if (post.liked) -1 else 1)
        dao.edit<Post>(POST, post.id) { changed }
        return changed
    }

    override suspend fun toggleSave(post: Post): Post {
        done { if (post.saved) net.api.unsave(post.id) else net.api.save(post.id) }
        val changed = post.copy(saved = !post.saved)
        dao.edit<Post>(POST, post.id) { changed }
        return changed
    }

    override suspend fun publish(title: String, body: String) {
        dao.put(rows(listOf(call { net.api.publish(NewPostBody(title, body)) })))
    }
}

class DefaultChatRepository(private val net: Network, private val dao: CacheDao) : ChatRepository {
    override val chats: Flow<List<Chat>> = dao.flow(CHAT)

    private fun row(chat: Chat, position: Int) =
        item(CHAT, chat.id, chat, author = chat.professionalId.orEmpty(), position = position)

    override suspend fun refresh() {
        dao.replace(CHAT, "", allPages { net.api.chats(it) }.mapIndexed { i, chat -> row(chat, i) })
    }

    override fun messages(chatId: String): Flow<List<Message>> =
        dao.flow<Message>(MESSAGE, chatId).map { list -> list.sortedWith(oldestFirst({ it.createdAt }, { it.id })) }

    private fun rows(chatId: String, messages: List<Message>) =
        messages.map { item(MESSAGE, it.id, it, parent = chatId, author = it.sender.id) }

    // shortcut: ao voltar à conversa (reset = false) só a página mais nova é buscada; com mais de 20
    // mensagens perdidas fica um buraco até reabrir. Resolver quando o contrato tiver push/tempo real.
    override suspend fun refreshMessages(chatId: String, reset: Boolean): String? {
        val page = call { net.api.messages(chatId, null) }
        val rows = rows(chatId, page.items)
        if (reset) dao.replace(MESSAGE, chatId, rows) else dao.put(rows)
        page.items.maxByOrNull { instant(it.createdAt)?.toEpochMilli() ?: 0L }?.let { newest ->
            // Falhar ao marcar como lida não pode esconder as mensagens.
            try {
                done { net.api.read(chatId, ReadBody(newest.id)) }
                dao.edit<Chat>(CHAT, chatId) { it.copy(unreadCount = 0) }
            } catch (_: AppError) {
            }
        }
        return page.nextCursor
    }

    override suspend fun olderMessages(chatId: String, cursor: String): String? {
        val page = call { net.api.messages(chatId, cursor) }
        dao.put(rows(chatId, page.items))
        return page.nextCursor
    }

    override suspend fun send(chatId: String, clientId: String, text: String) {
        val message = call { net.api.send(chatId, NewMessageBody(clientId, text)) }
        dao.put(rows(chatId, listOf(message)))
        dao.edit<Chat>(CHAT, chatId) { it.copy(lastMessage = message) }
    }

    override suspend fun openDirect(professionalId: String): String {
        val chat = call { net.api.openChat(OpenChatBody(professionalId)) }
        dao.put(listOf(row(chat, dao.get(CHAT, chat.id)?.position ?: 0)))
        return chat.id
    }

    override suspend fun setMembership(chatId: String, joined: Boolean) {
        done { if (joined) net.api.join(chatId) else net.api.leave(chatId) }
        if (!joined) dao.clear(MESSAGE, chatId)
        dao.edit<Chat>(CHAT, chatId) { it.copy(joined = joined, unreadCount = 0) }
    }
}

class DefaultPlaceRepository(private val net: Network, private val dao: CacheDao) : PlaceRepository {
    override val places: Flow<List<Place>> = dao.flow(PLACE)

    override suspend fun refresh() {
        dao.replace(PLACE, "", allPages { net.api.places(it) }.map { item(PLACE, it.id, it) })
    }
}

class DefaultProfessionalRepository(private val net: Network) : ProfessionalRepository {
    override suspend fun all() = allPages { net.api.professionals(it) }
    override suspend fun get(id: String) = call { net.api.professional(id) }
}
