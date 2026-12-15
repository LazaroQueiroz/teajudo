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
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.Red

/** Fundo azul das telas de entrada, com a engrenagem de configurações no canto. */
@Composable
internal fun BlueScreen(onSettings: (() -> Unit)?, content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(Blue).statusBarsPadding()) {
        if (onSettings != null) IconButton(onSettings, Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Filled.Settings, "Configurações", tint = Color.White)
        }
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) { content() }
    }

@Composable
fun LandingScreen(onLogin: () -> Unit, onSignUp: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    Logo(64.dp)
    Text("TEAjudo", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
    Gap(24.dp)
    NavyButton("Entrar", Modifier.fillMaxWidth(0.6f), onClick = onLogin)
    Button(
        onSignUp, Modifier.fillMaxWidth(0.6f),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Navy),
    ) { Text("Cadastrar-se") }
}

@Composable
fun UserSelectionScreen(onPick: (Role) -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    Brand("Como você pretende\nusar o app?")
    Gap(24.dp)
    RoleCard("Sou pai/mãe/tutor", "Receba suporte e informações para apoiar seu filho", Icons.Filled.Face) { onPick(Role.FAMILY) }
    Gap(16.dp)
    RoleCard("Sou profissional", "Compartilhe conhecimento e conecte-se com famílias", Icons.Filled.Person) { onPick(Role.PROFESSIONAL) }
}

@Composable
private fun RoleCard(title: String, text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) = Card(
    Modifier.fillMaxWidth(0.8f).clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = Color.White),
) {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontWeight = FontWeight.Bold)
        Icon(icon, null, Modifier.size(48.dp).padding(8.dp))
        Text(text, textAlign = TextAlign.Center, fontSize = 13.sp)
    }
}

@Composable
private fun FormCard(content: @Composable () -> Unit) = Card(
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
) { Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() } }

@Composable
private fun Field(label: String, value: String, hint: String, password: Boolean = false, email: Boolean = false, last: Boolean = false, onChange: (String) -> Unit) =
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(),
        label = { Text(label) }, placeholder = { Text(hint) }, singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = when { password -> KeyboardType.Password; email -> KeyboardType.Email; else -> KeyboardType.Text },
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
    )

@Composable
private fun ErrorText(error: String?) {
    if (error != null) Text(error, color = Red, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Check(label: String, checked: Boolean, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(checked, role = SemanticsRole.Checkbox, onValueChange = onChange).padding(vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked, null)
    Text(label, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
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
    Brand("Cadastro")
    Gap(16.dp)
    FormCard {
        Field("Nome", name, "Seu nome completo") { name = it }
        Field("Função", occupation, if (role == Role.FAMILY) "tutor, responsável..." else "psicólogo, pedagoga...") { occupation = it }
        Field("Email", email, "exemplo@gmail.com", email = true) { email = it }
        Field("Senha", password, "mínimo de 8 caracteres", password = true, last = true) { password = it }
        Check("Tenho 18 anos ou mais", adult) { adult = it }
        Check("Aceito os termos de uso e o tratamento dos meus dados (versão 2026-12)", consent) { consent = it }
        ErrorText(ui.error)
        Gap(12.dp)
        NavyButton(if (ui.loading) "Enviando..." else "Cadastrar", enabled = !ui.loading) {
            vm.register(name, occupation, email, password, role, consent, adult)
        }
    }
    BackLink(onBack)
}

@Composable
fun LoginScreen(vm: AuthViewModel, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    Brand("Login")
    Gap(16.dp)
    FormCard {
        Field("Email", email, "exemplo@gmail.com", email = true) { email = it }
        Field("Senha", password, "••••••••", password = true, last = true) { password = it }
        ErrorText(ui.error)
        Gap(12.dp)
        NavyButton(if (ui.loading) "Entrando..." else "Entrar", enabled = !ui.loading) { vm.login(email, password) }
    }
    BackLink(onBack)
}
