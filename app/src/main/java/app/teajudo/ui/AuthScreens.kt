package app.teajudo.ui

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
import androidx.compose.material3.Switch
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
import app.teajudo.data.Role
import app.teajudo.data.TeaRepository

/** Fundo azul das telas de entrada, com a engrenagem de configurações no canto. */
@Composable
private fun BlueScreen(onSettings: (() -> Unit)?, content: @Composable () -> Unit) =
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
    NavyButton("Entrar", Modifier.fillMaxWidth(0.6f), onLogin)
    Button(
        onSignUp, Modifier.fillMaxWidth(0.6f),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Navy),
    ) { Text("Cadastrar-se") }
}

@Composable
fun UserSelectionScreen(onPick: (Role) -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    Brand("Como você pretende\nusar o app?")
    Gap(24.dp)
    RoleCard("Sou pai/mãe/tutor", "Receba suporte e informações para apoiar seu filho", Icons.Filled.Face) { onPick(Role.FAMILIA) }
    Gap(16.dp)
    RoleCard("Sou profissional", "Compartilhe conhecimento e conecte-se com famílias", Icons.Filled.Person) { onPick(Role.PROFISSIONAL) }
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
fun SignUpScreen(repo: TeaRepository, role: Role, onDone: () -> Unit, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    var name by rememberSaveable { mutableStateOf("") }
    var funcao by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Brand("Cadastro")
    Gap(16.dp)
    FormCard {
        Field("Nome", name, "Seu nome completo") { name = it }
        Field("Função", funcao, if (role == Role.FAMILIA) "tutor, responsável..." else "psicólogo, pedagoga...") { funcao = it }
        Field("Email", email, "exemplo@gmail.com", email = true) { email = it }
        Field("Senha", password, "mínimo de 6 caracteres", password = true, last = true) { password = it }
        ErrorText(error)
        Gap(12.dp)
        NavyButton("Cadastrar") {
            error = repo.register(name, funcao, email, password, role)
            if (error == null) onDone()
        }
    }
    BackLink(onBack)
}

@Composable
fun LoginScreen(repo: TeaRepository, onDone: () -> Unit, onBack: () -> Unit, onSettings: () -> Unit) = BlueScreen(onSettings) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Brand("Login")
    Gap(16.dp)
    FormCard {
        Field("Email", email, "exemplo@gmail.com", email = true) { email = it }
        Field("Senha", password, "••••••••", password = true, last = true) { password = it }
        ErrorText(error)
        Gap(12.dp)
        NavyButton("Entrar") {
            error = repo.login(email, password)
            if (error == null) onDone()
        }
    }
    BackLink(onBack)
}

@Composable
fun SettingsScreen(repo: TeaRepository, onBack: () -> Unit) = BlueScreen(null) {
    Column(Modifier.fillMaxWidth(0.8f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Idioma", color = Color.White, modifier = Modifier.weight(1f))
            Text("Português", color = Yellow)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Notificações", color = Color.White, modifier = Modifier.weight(1f))
            Text(if (repo.notifications) "Ativadas" else "Desativadas", color = Yellow, modifier = Modifier.padding(end = 8.dp))
            Switch(repo.notifications, { repo.notifications = it })
        }
    }
    Gap(48.dp)
    BackLink(onBack)
}
