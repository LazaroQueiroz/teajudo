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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import app.teajudo.ui.auth.ErrorText
import app.teajudo.ui.auth.PasswordToggle
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.semantics.heading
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
import app.teajudo.ui.components.BlueHeader
import app.teajudo.ui.components.Gap
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.TextGray
import app.teajudo.ui.theme.Yellow

@Composable
fun SettingsScreen(vm: AccountViewModel, onBack: () -> Unit) = BlueScreen(null, center = false) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var deleting by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) }
        Text("Configurações", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
    }
    Gap(16.dp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Idioma: Português", color = Color.White, fontSize = 16.sp)
        ui.user?.let { user ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(user.notifications, role = SemanticsRole.Switch, onValueChange = vm::setNotifications),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Notificações", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(if (user.notifications) "Ativadas" else "Desativadas", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
                Switch(
                    user.notifications, null,
                    // Trilha branca ligada / contorno branco desligado: contrasta com o fundo azul nos dois estados.
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Blue, checkedTrackColor = Color.White, checkedBorderColor = Color.White,
                        uncheckedThumbColor = Color.White, uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = Color.White,
                    ),
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 24.dp).background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Excluir conta", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Apaga seu perfil, suas mensagens e seus dados pessoais. Não dá para desfazer.", fontSize = 14.sp)
                Button(
                    { vm.clearError(); deleting = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                ) { Text("Excluir minha conta") }
            }
        }
        if (!deleting) ui.error?.let { Text(it, color = Color.White, fontSize = 14.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
    }
    if (deleting) {
        var password by remember { mutableStateOf("") }
        var shown by remember { mutableStateOf(false) }
        val canDelete = !ui.busy && password.isNotEmpty()
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Excluir conta?") },
            text = {
                Column {
                    Text("Sua conta, seu perfil, suas mensagens e seus dados pessoais serão apagados. Não dá para desfazer.", fontSize = 14.sp)
                    OutlinedTextField(
                        password, { password = it }, Modifier.fillMaxWidth(),
                        label = { Text("Sua senha") }, singleLine = true,
                        visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { PasswordToggle(shown) { shown = !shown } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (canDelete) vm.deleteAccount(password) }),
                    )
                    ErrorText(ui.error)
                }
            },
            confirmButton = {
                TextButton({ vm.deleteAccount(password) }, enabled = canDelete) { Text("Excluir", color = if (canDelete) ErrorRed else Color.Unspecified) }
            },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
fun ProfileScreen(vm: AccountViewModel, modifier: Modifier, onBack: () -> Unit, onOpenChat: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    val user = ui.user ?: return Column(modifier) {
        BlueHeader(onBack) {}
        Status(ui.loading, ui.error, true, "Não foi possível carregar seu perfil.", vm::refresh)
    }
    Column(modifier.verticalScroll(rememberScrollState())) {
        BlueHeader(onBack) { Avatar(user.name, 96.dp) }
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(user.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("${user.occupation.ifBlank { user.role.label }} · ${user.email}", color = TextGray, fontSize = 14.sp)
        }
        if (user.role == Role.PROFESSIONAL) ProfessionalRegistration(user.professionalStatus, ui.busy, vm::registerProfessional)
        Text("Grupos que faço parte", fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp, 0.dp))
        Status(ui.loading, ui.error, ui.groups.isEmpty(), "Você ainda não entrou em nenhum grupo.", vm::refresh)
        ui.groups.forEach { chat ->
            Row(
                Modifier.fillMaxWidth().clickable(role = SemanticsRole.Button) { onOpenChat(chat.id) }.padding(16.dp, 12.dp),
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
                var tried by rememberSaveable { mutableStateOf(false) }
                Text("Envie seu registro para ser verificado e poder publicar.", color = TextGray, fontSize = 14.sp)
                RegistryField("Especialidade", specialty, tried, KeyboardCapitalization.Sentences, false) { specialty = it.take(80) }
                RegistryField("Conselho (ex.: CRM-PB)", council, tried, KeyboardCapitalization.Characters, false) { council = it.take(20) }
                RegistryField("Número do registro", registry, tried, KeyboardCapitalization.None, true) { registry = it.take(30) }
                NavyButton(if (busy) "Enviando..." else "Enviar para análise", enabled = !busy) {
                    tried = true
                    if (specialty.isNotBlank() && council.isNotBlank() && registry.isNotBlank()) onSubmit(specialty, council, registry)
                }
            }
        }
    }

@Composable
private fun RegistryField(label: String, value: String, tried: Boolean, cap: KeyboardCapitalization, last: Boolean, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val error = tried && value.isBlank()
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        isError = error, supportingText = { Text(if (error) "Preencha este campo" else " ") },
        keyboardOptions = KeyboardOptions(capitalization = cap, imeAction = if (last) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }, onDone = { focus.clearFocus() }),
    )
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
    perks.forEach { Text("• $it", fontSize = 14.sp, modifier = Modifier.fillMaxWidth()) }
    footer()
}
