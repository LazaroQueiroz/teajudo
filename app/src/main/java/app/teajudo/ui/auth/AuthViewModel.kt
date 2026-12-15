package app.teajudo.ui.auth

import androidx.lifecycle.ViewModel
import app.teajudo.data.AuthRepository
import app.teajudo.model.Role
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AuthUi(val loading: Boolean = false, val error: String? = null)

private val EMAIL = Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""")

/** Entrar e cadastrar. Ao dar certo, a sessão muda e a navegação leva ao feed. */
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {
    private val ui = MutableStateFlow(AuthUi())
    val state = ui.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isEmpty()) ui.value = AuthUi(error = "Informe e-mail e senha")
        else submit { auth.login(email.trim().lowercase(), password) }
    }

    fun register(name: String, occupation: String, email: String, password: String, role: Role, consent: Boolean, adult: Boolean) {
        val mail = email.trim().lowercase()
        val error = when {
            name.isBlank() -> "Informe seu nome"
            !EMAIL.matches(mail) -> "E-mail inválido"
            password.length !in 8..128 -> "A senha precisa ter de 8 a 128 caracteres"
            !adult -> "É preciso ter 18 anos ou mais"
            !consent -> "É preciso aceitar os termos"
            else -> null
        }
        if (error != null) ui.value = AuthUi(error = error)
        else submit { auth.register(name.trim().take(80), occupation.trim().take(80), mail, password, role) }
    }

    private fun submit(action: suspend () -> Unit) {
        if (ui.value.loading) return
        ui.value = AuthUi(loading = true)
        attempt({ ui.value = AuthUi(error = it) }) {
            action()
            ui.value = AuthUi()
        }
    }
}
