package app.teajudo.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.teajudo.data.AuthRepository
import app.teajudo.data.FeedRepository
import app.teajudo.model.Comment
import app.teajudo.model.Post
import app.teajudo.model.ProfessionalStatus
import app.teajudo.model.matches
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

const val DEBOUNCE_MS = 300L

/** Curtir e salvar, iguais no feed, nos salvos e na publicação aberta. */
abstract class PostActionsViewModel(protected val feed: FeedRepository) : ViewModel() {
    // Um toque por vez em cada publicação, para o contador não se perder.
    private val busy = mutableSetOf<String>()

    fun toggleLike(post: Post) = change(post) { feed.toggleLike(it) }
    fun toggleSave(post: Post) = change(post) { feed.toggleSave(it) }

    private fun change(post: Post, action: suspend (Post) -> Post) {
        if (!busy.add(post.id)) return
        onError(null)
        attempt(::onError) { onChanged(action(post)) }.invokeOnCompletion { busy.remove(post.id) }
    }

    protected abstract fun onChanged(post: Post)
    protected abstract fun onError(error: String?)
}

data class FeedUi(
    val query: String = "",
    val posts: List<Post> = emptyList(),
    val loading: Boolean = true,
    /** Puxar para atualizar: só o indicador do puxão gira, sem segundo spinner. */
    val refreshing: Boolean = false,
    val error: String? = null,
    /** O erro veio do "carregar mais": o retry deve repetir a página, não a atualização. */
    val moreFailed: Boolean = false,
    /** Falha ao curtir/salvar; não é erro do feed. */
    val actionError: String? = null,
    val hasMore: Boolean = false,
    val canPublish: Boolean = false,
)

class FeedViewModel(feed: FeedRepository, private val auth: AuthRepository) : PostActionsViewModel(feed) {
    private data class Local(
        val query: String = "",
        val results: List<Post> = emptyList(),
        val loading: Boolean = false,
        val refreshing: Boolean = false,
        val error: String? = null,
        val moreFailed: Boolean = false,
        val actionError: String? = null,
        val feedNext: String? = null,
        val searchNext: String? = null,
    )

    private val local = MutableStateFlow(Local())
    private var job: Job? = null

    val state = combine(local, feed.posts, auth.user) { s, cached, user ->
        val searching = s.query.isNotBlank()
        FeedUi(
            query = s.query,
            posts = if (searching) s.results else cached,
            loading = s.loading,
            refreshing = s.refreshing && s.loading,
            error = s.error,
            moreFailed = s.moreFailed,
            actionError = s.actionError,
            hasMore = (if (searching) s.searchNext else s.feedNext) != null,
            canPublish = user?.professionalStatus == ProfessionalStatus.VERIFIED,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FeedUi())

    init {
        refresh()
    }

    fun onQuery(query: String) {
        if (query == local.value.query) return
        job?.cancel()
        local.update { it.copy(query = query, results = emptyList(), searchNext = null, error = null, moreFailed = false, actionError = null, refreshing = false, loading = query.isNotBlank()) }
        if (query.isNotBlank()) search(DEBOUNCE_MS)
    }

    fun refresh(pull: Boolean = false) {
        if (local.value.query.isNotBlank()) return search(0, pull)
        job?.cancel()
        local.update { it.copy(loading = true, refreshing = pull, error = null, actionError = null, moreFailed = false) }
        job = attempt(::fail) {
            val next = feed.refresh()
            local.update { it.copy(loading = false, feedNext = next) }
        }
    }

    /** Refaz a busca ao voltar para a tela (curtidas e bloqueios podem ter mudado). */
    fun resume() {
        if (local.value.query.isNotBlank()) search(0)
    }

    fun loadMore() {
        val s = local.value
        if (s.loading) return
        local.update { it.copy(loading = true, refreshing = false, error = null, moreFailed = false) }
        job = attempt({ fail(it, more = true) }) {
            if (s.query.isBlank()) {
                val next = feed.more(s.feedNext ?: return@attempt)
                local.update { it.copy(loading = false, feedNext = next) }
            } else {
                val page = feed.search(s.query.trim().take(100), s.searchNext)
                local.update {
                    it.copy(loading = false, searchNext = page.nextCursor, results = (it.results + titleFirst(page.items, s.query)).distinctBy(Post::id))
                }
            }
        }
    }

    private fun search(wait: Long, pull: Boolean = false) {
        job?.cancel()
        val query = local.value.query
        local.update { it.copy(loading = true, refreshing = pull, error = null, moreFailed = false) }
        job = attempt(::fail) {
            delay(wait)
            val page = feed.search(query.trim().take(100), null)
            local.update { it.copy(loading = false, searchNext = page.nextCursor, results = titleFirst(page.items, query)) }
        }
    }

    // Quem bate no título vem primeiro, dentro de cada página.
    private fun titleFirst(posts: List<Post>, query: String) = posts.sortedByDescending { matches(query, it.title) }

    private fun fail(error: String, more: Boolean = false) = local.update { it.copy(loading = false, refreshing = false, error = error, moreFailed = more) }

    override fun onChanged(post: Post) = local.update { s -> s.copy(results = s.results.map { if (it.id == post.id) post else it }) }
    override fun onError(error: String?) = local.update { it.copy(actionError = error) }

    fun dismissActionError() = onError(null)
}

data class SavedUi(
    val posts: List<Post> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val moreFailed: Boolean = false,
    val next: String? = null,
)

class SavedViewModel(feed: FeedRepository) : PostActionsViewModel(feed) {
    private val ui = MutableStateFlow(SavedUi(loading = true))
    val state = ui.asStateFlow()
    private var job: Job? = null

    fun refresh() = load(null)
    fun loadMore() {
        ui.value.next?.let(::load)
    }

    private fun load(cursor: String?) {
        job?.cancel()
        ui.update { it.copy(loading = true, error = null, moreFailed = false) }
        job = attempt({ error -> ui.update { it.copy(loading = false, error = error, moreFailed = cursor != null) } }) {
            val page = feed.saved(cursor)
            ui.update {
                SavedUi(posts = if (cursor == null) page.items else (it.posts + page.items).distinctBy(Post::id), next = page.nextCursor)
            }
        }
    }

    // Dessalvar tira o card da lista na hora.
    override fun onChanged(post: Post) = ui.update { s -> s.copy(posts = if (post.saved) s.posts.map { if (it.id == post.id) post else it } else s.posts.filter { it.id != post.id }) }
    override fun onError(error: String?) = ui.update { it.copy(error = error) }
}

data class PostUi(
    val post: Post? = null,
    val comments: List<Comment> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val next: String? = null,
    val sending: Boolean = false,
    val myId: String? = null,
)

class PostViewModel(feed: FeedRepository, auth: AuthRepository, private val id: String) : PostActionsViewModel(feed) {
    private val ui = MutableStateFlow(PostUi(myId = auth.user.value?.id))
    val state = ui.asStateFlow()
    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        job?.cancel()
        ui.update { it.copy(loading = true, error = null) }
        job = attempt(::fail) {
            val post = feed.post(id)
            ui.update { it.copy(post = post) }
            val page = feed.comments(id, null)
            ui.update { it.copy(comments = page.items, next = page.nextCursor, loading = false) }
        }
    }

    fun loadMore() {
        val cursor = ui.value.next ?: return
        if (ui.value.loading) return
        ui.update { it.copy(loading = true, error = null) }
        job = attempt(::fail) {
            val page = feed.comments(id, cursor)
            ui.update { it.copy(comments = (it.comments + page.items).distinctBy(Comment::id), next = page.nextCursor, loading = false) }
        }
    }

    /** Ignora comentários em branco; [onSent] limpa o campo só se publicou. */
    fun comment(text: String, onSent: () -> Unit) {
        if (text.isBlank() || ui.value.sending) return
        ui.update { it.copy(sending = true, error = null) }
        attempt({ error -> ui.update { it.copy(sending = false, error = error) } }) {
            val comment = feed.comment(id, text.trim())
            ui.update {
                it.copy(
                    sending = false,
                    comments = (it.comments + comment).distinctBy(Comment::id),
                    post = it.post?.run { copy(commentCount = commentCount + 1) },
                )
            }
            onSent()
        }
    }

    private fun fail(error: String) = ui.update { it.copy(loading = false, error = error) }

    fun clearError() = ui.update { it.copy(error = null) }

    override fun onChanged(post: Post) = ui.update { it.copy(post = post) }
    override fun onError(error: String?) = ui.update { it.copy(error = error) }
}

data class PublishUi(val loading: Boolean = false, val error: String? = null)

class PublishViewModel(private val feed: FeedRepository) : ViewModel() {
    private val ui = MutableStateFlow(PublishUi())
    val state = ui.asStateFlow()

    fun clearError() = ui.update { it.copy(error = null) }

    fun publish(title: String, body: String, onDone: () -> Unit) {
        if (ui.value.loading) return
        if (title.isBlank() || body.isBlank()) {
            ui.value = PublishUi(error = "Preencha o título e o texto")
            return
        }
        ui.value = PublishUi(loading = true)
        attempt({ ui.value = PublishUi(error = it) }) {
            feed.publish(title.trim(), body.trim())
            onDone()
        }
    }
}
