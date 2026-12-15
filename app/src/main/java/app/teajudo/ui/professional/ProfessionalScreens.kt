package app.teajudo.ui.professional

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.ui.components.Avatar
import app.teajudo.ui.components.BlueHeader
import app.teajudo.ui.components.Status
import app.teajudo.ui.components.brl
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Bubble
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.TextGray

@Composable
fun ProfessionalScreen(
    vm: ProfessionalViewModel, modifier: Modifier,
    onBack: () -> Unit, onMessage: (String) -> Unit, onProduct: (String) -> Unit, onPosts: () -> Unit,
) {
    val ui by vm.state.collectAsStateWithLifecycle()
    Column(modifier.verticalScroll(rememberScrollState())) {
        val pro = ui.professional
        BlueHeader(onBack) { if (pro != null) Avatar(pro.name, 96.dp) }
        Status(ui.loading, ui.error, false, "", vm::refresh)
        if (pro == null) return@Column
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pro.name, color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (pro.verified) Icon(Icons.Filled.CheckCircle, "Profissional verificado", tint = Blue, modifier = Modifier.padding(start = 4.dp).size(18.dp))
            }
            Text(pro.specialty)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                RoundAction(Icons.Filled.Email, "Mensagem", primary = true, enabled = !ui.opening, busy = ui.opening) { vm.message(onMessage) }
                RoundAction(Icons.AutoMirrored.Filled.List, "Publicações", primary = false, onClick = onPosts)
            }
        }
        HorizontalDivider()
        Text("Catálogo do Profissional", style = MaterialTheme.typography.titleMedium, color = Navy, modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp))
        if (pro.products.isEmpty()) Text("Nenhum produto ainda.", Modifier.padding(16.dp), color = TextGray, fontSize = 14.sp)
        pro.products.forEach { product ->
            Card(
                Modifier.fillMaxWidth().padding(16.dp, 6.dp).clickable(onClickLabel = "Ver detalhes de ${product.title}") { onProduct(product.id) },
                colors = CardDefaults.cardColors(containerColor = Bubble),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(product.title, color = Blue, fontWeight = FontWeight.Bold)
                        Text(product.description, fontSize = 14.sp, maxLines = 2)
                        Text(brl(product.priceCents), fontWeight = FontWeight.Bold, color = Navy)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, primary: Boolean, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) =
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.defaultMinSize(64.dp, 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (busy) stateDescription = "Abrindo conversa"
                if (!enabled) disabled()
            }.padding(4.dp),
    ) {
        val bg = if (primary) Navy else Color.White
        Box(Modifier.size(48.dp).background(bg, RoundedCornerShape(24.dp)).border(2.dp, Navy, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            // O texto não muda, para o botão não alargar e deslocar o vizinho.
            if (busy) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(icon, null, tint = if (primary) Color.White else Navy)
        }
        Text(label, fontSize = 14.sp)
    }

/** Catálogo só de leitura: não há compra no app. */
@Composable
fun ProductScreen(vm: ProfessionalViewModel, productId: String, modifier: Modifier, onBack: () -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    Column(modifier.verticalScroll(rememberScrollState())) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
        val product = ui.professional?.products?.firstOrNull { it.id == productId }
        Status(ui.loading, ui.error, product == null, "Produto não encontrado.", vm::refresh)
        if (product == null) return@Column
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(product.title, color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(product.description, color = TextGray, fontSize = 14.sp)
            Text(brl(product.priceCents), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}
