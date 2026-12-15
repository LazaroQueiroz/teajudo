package app.teajudo.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.model.ProfessionalStatus
import app.teajudo.model.Role
import app.teajudo.ui.auth.BlueScreen
import app.teajudo.ui.components.NavyButton
import app.teajudo.ui.components.Avatar
import app.teajudo.ui.components.BackLink
import app.teajudo.ui.components.BlueHeader
import app.teajudo.ui.components.Gap
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.Red
import app.teajudo.ui.theme.TextGray
import app.teajudo.ui.theme.Yellow

@Composable
fun SettingsScreen(vm: AccountViewModel, onBack: () -> Unit) = BlueScreen(null) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var deleting by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(0.8f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Idioma", color = Color.White, modifier = Modifier.weight(1f))
            Text("Português", color = Yellow)
        }
        ui.user?.let { user ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Notificações", color = Color.White, modifier = Modifier.weight(1f))
                Text(if (user.notifications) "Ativadas" else "Desativadas", color = Yellow, modifier = Modifier.padding(end = 8.dp))
                Switch(user.notifications, vm::setNotifications)
            }
            TextButton({ vm.clearError(); deleting = true }, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Excluir minha conta", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        if (!deleting) ui.error?.let { Text(it, color = Color.White) }
    }
    Gap(48.dp)
    BackLink(onBack)
    if (deleting) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Excluir conta?") },
            text = {
                Column {
                    Text("Sua conta e seus dados pessoais serão apagados. Não dá para desfazer.")
                    OutlinedTextField(
                        password, { password = it }, Modifier.fillMaxWidth(),
                        label = { Text("Sua senha") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    ui.error?.let { Text(it, color = Red) }
                }
            },
            confirmButton = {
                TextButton({ vm.deleteAccount(password) }, enabled = !ui.busy && password.isNotEmpty()) { Text("Excluir", color = Red) }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
fun ProfileScreen(vm: AccountViewModel, modifier: Modifier, onBack: () -> Unit, onOpenChat: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    val user = ui.user ?: return
    Column(modifier.verticalScroll(rememberScrollState())) {
        BlueHeader(onBack) { Avatar(user.name, 96.dp) }
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(user.name, color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("${user.occupation.ifBlank { user.role.label }} · ${user.email}", color = TextGray, fontSize = 13.sp)
        }
        if (user.role == Role.PROFESSIONAL) ProfessionalRegistration(user.professionalStatus, ui.busy, vm::registerProfessional)
        Text("Grupos que faço parte", fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp, 0.dp))
        Status(ui.loading, ui.error, ui.groups.isEmpty(), "Você ainda não entrou em nenhum grupo.", vm::refresh)
        ui.groups.forEach { chat ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpenChat(chat.id) }.padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(chat.name, 32.dp)
                Text(chat.name, color = Blue, modifier = Modifier.padding(start = 10.dp))
            }
        }
    }
}

/** Registro no conselho: enviado uma vez, depois só acompanha a verificação. */
@Composable
private fun ProfessionalRegistration(status: ProfessionalStatus, busy: Boolean, onSubmit: (String, String, String) -> Unit) =
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Registro profissional", fontWeight = FontWeight.Bold)
        when (status) {
            ProfessionalStatus.PENDING -> Text("Em análise", color = Navy)
            ProfessionalStatus.VERIFIED -> Text("Perfil verificado", color = Navy)
            ProfessionalStatus.NONE -> {
                var specialty by rememberSaveable { mutableStateOf("") }
                var council by rememberSaveable { mutableStateOf("") }
                var registry by rememberSaveable { mutableStateOf("") }
                Text("Envie seu registro para ser verificado e poder publicar.", color = TextGray, fontSize = 13.sp)
                OutlinedTextField(specialty, { specialty = it.take(80) }, Modifier.fillMaxWidth(), label = { Text("Especialidade") }, singleLine = true)
                OutlinedTextField(council, { council = it.take(20) }, Modifier.fillMaxWidth(), label = { Text("Conselho (ex.: CRM-PB)") }, singleLine = true)
                OutlinedTextField(registry, { registry = it.take(30) }, Modifier.fillMaxWidth(), label = { Text("Número do registro") }, singleLine = true)
                NavyButton(if (busy) "Enviando..." else "Enviar para análise", enabled = !busy) { onSubmit(specialty, council, registry) }
            }
        }
    }

@Composable
fun PlansScreen(modifier: Modifier) =
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("PLANO ATUAL", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        PlanCard(Color(0xFFD6E8FF), "Gratuito", listOf("Acesso às comunidades", "Mapa com rede de apoio", "Feed de publicações")) {
            Text("GRATUITO", color = Navy, fontSize = 32.sp, fontWeight = FontWeight.Black)
        }
        Text("OUTROS PLANOS", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        PlanCard(Yellow, "Premium", listOf("Tudo do plano gratuito", "Chats exclusivos com profissionais", "Sem propagandas")) {
            Text("Em breve", color = Navy, fontSize = 32.sp, fontWeight = FontWeight.Black)
        }
    }

@Composable
private fun PlanCard(color: Color, name: String, perks: List<String>, footer: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().background(color, RoundedCornerShape(8.dp)).padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Text(name, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
    perks.forEach { Text("• $it", fontSize = 13.sp, modifier = Modifier.fillMaxWidth()) }
    footer()
}
