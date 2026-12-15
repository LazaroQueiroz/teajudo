package app.teajudo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.teajudo.model.AppError
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.TextGray
import kotlinx.coroutines.launch

/** Roda uma ação no escopo do ViewModel e entrega a falha como frase para a tela. */
fun ViewModel.attempt(onError: (String) -> Unit, block: suspend () -> Unit) = viewModelScope.launch {
    try {
        block()
    } catch (e: AppError) {
        onError(e.message)
    }
}

/** Carregando, erro com nova tentativa e lista vazia, nessa ordem de prioridade. */
@Composable
fun Status(loading: Boolean, error: String?, empty: Boolean, emptyText: String, onRetry: (() -> Unit)?) =
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (loading) CircularProgressIndicator(Modifier.padding(16.dp))
        if (error != null) Row(
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(error, color = ErrorRed, modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Assertive })
            if (onRetry != null) TextButton(onRetry) { Text("Tentar de novo") }
        } else if (empty && !loading) {
            Text(emptyText, color = TextGray, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
        }
    }
