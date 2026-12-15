package app.teajudo.ui.auth

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.model.Role
import app.teajudo.ui.components.BackLink
import app.teajudo.ui.components.Brand
import app.teajudo.ui.components.Gap
import app.teajudo.ui.components.Logo
import app.teajudo.ui.components.NavyButton
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.ErrorRed

/** Fundo azul das telas de entrada, com a engrenagem de configurações no canto. */
@Composable
internal fun BlueScreen(onSettings: (() -> Unit)?, center: Boolean = true, content: @Composable () -> Unit) =
    // Inset horizontal: em paisagem a barra de navegação/recorte fica ao lado, não embaixo.
    Box(Modifier.fillMaxSize().background(Blue).statusBarsPadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        Column(
            Modifier.fillMaxSize().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (center) Arrangement.Center else Arrangement.Top,
        ) { content() }
        // Depois do Column: o Column ocupa a tela toda e, por baixo, interceptava o toque.
        if (onSettings != null) IconButton(onSettings, Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Filled.Settings, "Configurações", tint = Color.White)
        }
    }

@Composable
fun LandingScreen(onLogin: () -> Unit, onSignUp: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    Logo(64.dp)
    Text("TEAjudo", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
    Gap(24.dp)
    NavyButton("Entrar", Modifier.fillMaxWidth(), onClick = onLogin)
    Gap(12.dp)
    OutlinedButton(
        onSignUp, Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        border = BorderStroke(1.dp, Color.White),
    ) { Text("Cadastrar-se") }
}

@Composable
fun UserSelectionScreen(onPick: (Role) -> Unit, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    Brand("Como você pretende\nusar o app?")
    Gap(24.dp)
    RoleCard("Sou pai/mãe/tutor", "Receba suporte e informações para apoiar seu filho", Icons.Filled.Face) { onPick(Role.FAMILY) }
    Gap(16.dp)
    RoleCard("Sou profissional", "Compartilhe conhecimento e conecte-se com famílias", Icons.Filled.Person) { onPick(Role.PROFESSIONAL) }
    BackLink(onBack)
}

@Composable
private fun RoleCard(title: String, text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) = Card(
    Modifier.fillMaxWidth().clickable(role = SemanticsRole.Button, onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = Color.White),
) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontWeight = FontWeight.Bold)
        Icon(icon, null, Modifier.size(48.dp).padding(8.dp))
        Text(text, textAlign = TextAlign.Center, fontSize = 14.sp)
    }
}

@Composable
private fun FormCard(content: @Composable () -> Unit) = Card(
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
) { Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() } }

/** Botão de texto "Mostrar/Ocultar" da senha (o pacote de ícones estendido não está no projeto). */
@Composable
internal fun PasswordToggle(shown: Boolean, onToggle: () -> Unit) = TextButton(
    onToggle, Modifier.semantics { contentDescription = if (shown) "Ocultar senha" else "Mostrar senha" },
) { Text(if (shown) "Ocultar" else "Mostrar", Modifier.clearAndSetSemantics { }, fontSize = 14.sp) }

/** [error] só vem preenchido depois da tentativa de envio; o espaço do erro fica sempre reservado. */
@Composable
private fun Field(
    label: String, value: String, hint: String, error: String?,
    type: KeyboardType = KeyboardType.Text, cap: KeyboardCapitalization = KeyboardCapitalization.None,
    password: Boolean = false, last: Boolean = false, onDone: () -> Unit = {}, onChange: (String) -> Unit,
) {
    val focus = LocalFocusManager.current
    var shown by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(),
        label = { Text(label) }, placeholder = { Text(hint) }, singleLine = true,
        isError = error != null, supportingText = { Text(error ?: " ") },
        visualTransformation = if (password && !shown) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (password) ({ PasswordToggle(shown) { shown = !shown } }) else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else type, capitalization = cap,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(
            onNext = { focus.moveFocus(FocusDirection.Down) },
            onDone = { focus.clearFocus(); onDone() },
        ),
    )
}

@Composable
internal fun ErrorText(error: String?) {
    if (error != null) Text(
        error, color = ErrorRed, fontSize = 14.sp,
        modifier = Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive },
    )
}

@Composable
private fun Check(label: String, checked: Boolean, error: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = SemanticsRole.Checkbox, onValueChange = onChange),
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked, null, colors = CheckboxDefaults.colors(uncheckedColor = if (error) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant))
    Column(Modifier.padding(start = 8.dp)) {
        Text(label, fontSize = 14.sp, color = if (error) ErrorRed else Color.Unspecified)
        if (error) Text("Marque para continuar", fontSize = 12.sp, color = ErrorRed)
    }
}

private fun emailProblem(email: String) = when {
    email.isBlank() -> "Informe seu e-mail"
    '@' !in email -> "E-mail inválido: falta o @"
    else -> null
}

@Composable
fun SignUpScreen(vm: AuthViewModel, role: Role, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var occupation by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var adult by rememberSaveable { mutableStateOf(false) }
    var consent by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val nameError = if (name.isBlank()) "Informe seu nome" else null
    val emailError = emailProblem(email)
    val passwordError = if (password.length < 8) "A senha precisa ter pelo menos 8 caracteres" else null
    fun submit() {
        tried = true
        if (nameError == null && emailError == null && passwordError == null && adult && consent) {
            vm.register(name, occupation, email, password, role, consent, adult)
        }
    }
    Brand(if (role == Role.FAMILY) "Cadastro de família" else "Cadastro de profissional")
    Gap(16.dp)
    FormCard {
        if (role == Role.PROFESSIONAL) {
            Text("Depois de entrar, envie seu registro no conselho pelo perfil para poder publicar.", fontSize = 14.sp)
            Gap(8.dp)
        }
        Field("Nome", name, "Seu nome completo", nameError.takeIf { tried }, cap = KeyboardCapitalization.Words) { name = it }
        Field("Função", occupation, if (role == Role.FAMILY) "tutor, responsável..." else "psicólogo, pedagoga...", null, cap = KeyboardCapitalization.Sentences) { occupation = it }
        Field("Email", email, "exemplo@gmail.com", emailError.takeIf { tried }, type = KeyboardType.Email) { email = it }
        Field("Senha", password, "mínimo de 8 caracteres", passwordError.takeIf { tried }, password = true, last = true) { password = it }
        Gap(8.dp)
        Check("Tenho 18 anos ou mais", adult, tried && !adult) { adult = it }
        Check("Aceito os termos de uso e o tratamento dos meus dados (versão 2026-12)", consent, tried && !consent) { consent = it }
        ErrorText(ui.error)
        Gap(12.dp)
        NavyButton(if (ui.loading) "Enviando..." else "Cadastrar", Modifier.fillMaxWidth(), enabled = !ui.loading, onClick = ::submit)
    }
    BackLink(onBack)
}

@Composable
fun LoginScreen(vm: AuthViewModel, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val emailError = emailProblem(email)
    val passwordError = if (password.isEmpty()) "Informe sua senha" else null
    fun submit() {
        tried = true
        if (emailError == null && passwordError == null && !ui.loading) vm.login(email, password)
    }
    Brand("Login")
    Gap(16.dp)
    FormCard {
        Field("Email", email, "exemplo@gmail.com", emailError.takeIf { tried }, type = KeyboardType.Email) { email = it }
        Field("Senha", password, "••••••••", passwordError.takeIf { tried }, password = true, last = true, onDone = ::submit) { password = it }
        ErrorText(ui.error)
        Gap(12.dp)
        NavyButton(if (ui.loading) "Entrando..." else "Entrar", Modifier.fillMaxWidth(), enabled = !ui.loading, onClick = ::submit)
    }
    BackLink(onBack)
}
