package app.teajudo.ui.professional

import androidx.lifecycle.ViewModel
import app.teajudo.data.ChatRepository
import app.teajudo.data.ProfessionalRepository
import app.teajudo.model.Professional
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ProfessionalUi(
    val professional: Professional? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val opening: Boolean = false,
)

class ProfessionalViewModel(
    private val repo: ProfessionalRepository,
    private val chats: ChatRepository,
    private val id: String,
) : ViewModel() {
    private val ui = MutableStateFlow(ProfessionalUi())
    val state = ui.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        ui.update { it.copy(loading = true, error = null) }
        attempt(::fail) {
            val professional = repo.get(id)
            ui.update { it.copy(professional = professional, loading = false) }
        }
    }

    fun message(onOpen: (String) -> Unit) {
        if (ui.value.opening) return
        ui.update { it.copy(opening = true, error = null) }
        attempt(::fail) {
            val chat = chats.openDirect(id)
            ui.update { it.copy(opening = false) }
            onOpen(chat)
        }
    }

    private fun fail(error: String) = ui.update { it.copy(loading = false, opening = false, error = error) }
}
