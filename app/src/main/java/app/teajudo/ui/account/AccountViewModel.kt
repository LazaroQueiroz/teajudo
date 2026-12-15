package app.teajudo.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.teajudo.data.AuthRepository
import app.teajudo.data.ChatRepository
import app.teajudo.model.Chat
import app.teajudo.model.ChatKind
import app.teajudo.model.User
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class AccountUi(
    val user: User? = null,
    val groups: List<Chat> = emptyList(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
)

/** Dados pessoais e configurações. */
class AccountViewModel(private val auth: AuthRepository, private val chats: ChatRepository) : ViewModel() {
    private val ui = MutableStateFlow(AccountUi())
    val state = combine(ui, auth.user, chats.chats) { s, user, list ->
        s.copy(user = user, groups = list.filter { it.kind == ChatKind.GROUP && it.joined })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AccountUi(user = auth.user.value))

    fun refresh() {
        if (auth.user.value == null) return
        ui.update { it.copy(loading = true, error = null) }
        attempt(::fail) {
            auth.refreshMe()
            chats.refresh()
            ui.update { it.copy(loading = false) }
        }
    }

    fun setNotifications(enabled: Boolean) {
        ui.update { it.copy(error = null) }
        attempt(::fail) { auth.setNotifications(enabled) }
    }

    fun registerProfessional(specialty: String, council: String, registry: String) {
        if (ui.value.busy) return
        if (specialty.isBlank() || council.isBlank() || registry.isBlank()) return fail("Preencha especialidade, conselho e registro")
        ui.update { it.copy(busy = true, error = null) }
        attempt(::fail) {
            auth.registerProfessional(specialty.trim(), council.trim(), registry.trim())
            ui.update { it.copy(busy = false) }
        }
    }

    fun deleteAccount(password: String) {
        if (ui.value.busy) return
        ui.update { it.copy(busy = true, error = null) }
        attempt(::fail) { auth.deleteAccount(password) }
    }

    fun clearError() = ui.update { it.copy(error = null) }

    private fun fail(error: String) = ui.update { it.copy(loading = false, busy = false, error = error) }
}
