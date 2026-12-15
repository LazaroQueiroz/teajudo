package app.teajudo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.data.AuthRepository
import app.teajudo.model.Author
import app.teajudo.model.ReportTarget
import app.teajudo.ui.theme.Red
import app.teajudo.ui.theme.TextGray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ModerationUi(
    val reporting: Pair<ReportTarget, String>? = null,
    val blocking: Author? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val reported: Boolean = false,
    /** Preenchido quando o bloqueio dá certo, até a tela reagir. */
    val blockedId: String? = null,
)

class ModerationViewModel(private val auth: AuthRepository) : ViewModel() {
    private val ui = MutableStateFlow(ModerationUi())
    val state = ui.asStateFlow()

    fun report(target: ReportTarget, id: String) = ui.update { ModerationUi(reporting = target to id) }
    fun askBlock(author: Author) = ui.update { ModerationUi(blocking = author) }
    fun dismiss() = ui.update { ModerationUi() }

    fun sendReport(reason: String) {
        val (target, id) = ui.value.reporting ?: return
        if (ui.value.busy || reason.isBlank()) return
        ui.update { it.copy(busy = true, error = null) }
        attempt({ error -> ui.update { it.copy(busy = false, error = error) } }) {
            auth.report(target, id, reason.trim())
            ui.value = ModerationUi(reported = true)
        }
    }

    fun confirmBlock() {
        val author = ui.value.blocking ?: return
        if (ui.value.busy) return
        ui.update { it.copy(busy = true, error = null) }
        attempt({ error -> ui.update { it.copy(busy = false, error = error) } }) {
            auth.block(author.id)
            ui.value = ModerationUi(blockedId = author.id)
        }
    }
}

/** Menu "denunciar / bloquear" de uma publicação, comentário ou mensagem de outra pessoa. */
@Composable
fun MoreMenu(vm: ModerationViewModel, target: ReportTarget, id: String, author: Author) = Box {
    var open by remember { mutableStateOf(false) }
    IconButton({ open = true }) { Icon(Icons.Filled.MoreVert, "Opções: denunciar ou bloquear ${author.name}", tint = TextGray) }
    DropdownMenu(open, { open = false }) {
        DropdownMenuItem({ Text("Denunciar") }, { open = false; vm.report(target, id) })
        DropdownMenuItem({ Text("Bloquear ${author.name}") }, { open = false; vm.askBlock(author) })
    }
}

@Composable
fun ModerationDialogs(vm: ModerationViewModel, onBlocked: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.blockedId) { ui.blockedId?.let { vm.dismiss(); onBlocked(it) } }
    if (ui.reporting != null) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Denunciar") },
            text = {
                Column {
                    OutlinedTextField(
                        reason, { reason = it.take(500) }, Modifier.fillMaxWidth(),
                        label = { Text("Motivo") }, maxLines = 4,
                    )
                    ui.error?.let { Text(it, color = Red) }
                }
            },
            confirmButton = { TextButton({ vm.sendReport(reason) }, enabled = !ui.busy && reason.isNotBlank()) { Text("Enviar") } },
            dismissButton = { TextButton(vm::dismiss) { Text("Cancelar") } },
        )
    }
    ui.blocking?.let { author ->
        AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Bloquear ${author.name}?") },
            text = {
                Column {
                    Text("Você deixa de ver as publicações, comentários e mensagens dessa pessoa.")
                    ui.error?.let { Text(it, color = Red) }
                }
            },
            confirmButton = { TextButton(vm::confirmBlock, enabled = !ui.busy) { Text("Bloquear") } },
            dismissButton = { TextButton(vm::dismiss) { Text("Cancelar") } },
        )
    }
    if (ui.reported) AlertDialog(
        onDismissRequest = vm::dismiss,
        text = { Text("Denúncia enviada. Obrigado.") },
        confirmButton = { TextButton(vm::dismiss) { Text("OK") } },
    )
}
