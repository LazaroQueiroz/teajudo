package app.teajudo.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.teajudo.data.AuthRepository
import app.teajudo.data.ChatRepository
import app.teajudo.data.ProfessionalRepository
import app.teajudo.model.Chat
import app.teajudo.model.ChatKind
import app.teajudo.model.Message
import app.teajudo.model.Professional
import app.teajudo.model.matches
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ChatsUi(
    val query: String = "",
    val onlyDirect: Boolean = false,
    val chats: List<Chat> = emptyList(),
    /** Verificados com quem ainda não há conversa (só no filtro "Específicos"). */
    val professionals: List<Professional> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

class ChatsViewModel(
    private val repo: ChatRepository,
    private val directory: ProfessionalRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val ui = MutableStateFlow(ChatsUi())
    private val myId = auth.user.value?.id
    private var job: Job? = null

    val state = combine(ui, repo.chats) { s, all ->
        val taken = all.mapNotNull { it.professionalId }.toSet()
        s.copy(
            chats = all.filter { (!s.onlyDirect || it.kind == ChatKind.DIRECT) && matches(s.query, it.name) },
            professionals = if (!s.onlyDirect) emptyList()
            else s.professionals.filter { it.id != myId && it.id !in taken && matches(s.query, it.name, it.specialty) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatsUi(loading = true))

    fun onQuery(query: String) = ui.update { it.copy(query = query) }

    fun onFilter(onlyDirect: Boolean) = ui.update { it.copy(onlyDirect = onlyDirect) }

    fun refresh() {
        job?.cancel()
        ui.update { it.copy(loading = true, error = null) }
        job = attempt(::fail) {
            repo.refresh()
            val professionals = directory.all()
            ui.update { it.copy(professionals = professionals, loading = false) }
        }
    }

    fun join(chatId: String, onJoined: (String) -> Unit) {
        attempt(::fail) {
            repo.setMembership(chatId, true)
            onJoined(chatId)
        }
    }

    fun openDirect(professionalId: String, onOpen: (String) -> Unit) {
        attempt(::fail) { onOpen(repo.openDirect(professionalId)) }
    }

    private fun fail(error: String) = ui.update { it.copy(loading = false, error = error) }
}

data class ChatUi(
    val chat: Chat? = null,
    val messages: List<Message> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val older: String? = null,
    val sending: Boolean = false,
    val sendError: String? = null,
)

class ChatViewModel(private val repo: ChatRepository, private val id: String) : ViewModel() {
    private val ui = MutableStateFlow(ChatUi())
    private var loadedOnce = false
    private var job: Job? = null

    /** Texto e clientId da última tentativa: repetir o envio não duplica a mensagem. */
    private var pending: Pair<String, String>? = null

    private val chat = repo.chats.map { list -> list.firstOrNull { it.id == id } }

    val state = combine(ui, chat, repo.messages(id)) { s, chat, messages -> s.copy(chat = chat, messages = messages) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ChatUi())

    fun refresh() {
        job?.cancel()
        ui.update { it.copy(loading = true, error = null) }
        job = attempt(::fail) {
            // Grupo em que não entrei: o servidor não mostra as mensagens.
            if (repo.chats.first().firstOrNull { it.id == id }?.joined == false) {
                ui.update { it.copy(loading = false) }
                return@attempt
            }
            val next = repo.refreshMessages(id, reset = !loadedOnce)
            ui.update { it.copy(loading = false, older = if (loadedOnce) it.older else next) }
            loadedOnce = true
        }
    }

    fun loadOlder() {
        val cursor = ui.value.older ?: return
        if (ui.value.loading) return
        ui.update { it.copy(loading = true, error = null) }
        job = attempt(::fail) {
            val next = repo.olderMessages(id, cursor)
            ui.update { it.copy(loading = false, older = next) }
        }
    }

    /** Ignora mensagens em branco; [onSent] limpa o campo só se enviou. */
    fun send(text: String, onSent: () -> Unit) {
        val body = text.trim()
        if (body.isEmpty() || ui.value.sending) return
        val clientId = pending?.takeIf { it.first == body }?.second ?: UUID.randomUUID().toString()
        pending = body to clientId
        ui.update { it.copy(sending = true, sendError = null) }
        attempt({ error -> ui.update { it.copy(sending = false, sendError = error) } }) {
            repo.send(id, clientId, body)
            pending = null
            ui.update { it.copy(sending = false) }
            onSent()
        }
    }

    fun join() = membership(true) { refresh() }

    fun leave(onLeft: () -> Unit) = membership(false, onLeft)

    private fun membership(joined: Boolean, then: () -> Unit) {
        ui.update { it.copy(error = null) }
        attempt(::fail) {
            repo.setMembership(id, joined)
            then()
        }
    }

    private fun fail(error: String) = ui.update { it.copy(loading = false, error = error) }
}
