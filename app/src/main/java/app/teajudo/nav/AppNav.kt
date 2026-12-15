package app.teajudo.nav

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.teajudo.AppContainer
import app.teajudo.data.AuthRepository
import app.teajudo.model.Role
import app.teajudo.ui.account.AccountViewModel
import app.teajudo.ui.account.PlansScreen
import app.teajudo.ui.account.ProfileScreen
import app.teajudo.ui.account.SettingsScreen
import app.teajudo.ui.auth.AuthViewModel
import app.teajudo.ui.auth.LandingScreen
import app.teajudo.ui.auth.LoginScreen
import app.teajudo.ui.auth.SignUpScreen
import app.teajudo.ui.auth.UserSelectionScreen
import app.teajudo.ui.chat.ChatScreen
import app.teajudo.ui.chat.ChatViewModel
import app.teajudo.ui.chat.ChatsScreen
import app.teajudo.ui.chat.ChatsViewModel
import app.teajudo.ui.components.AppFrame
import app.teajudo.ui.components.ModerationViewModel
import app.teajudo.ui.components.Tab
import app.teajudo.ui.components.attempt
import app.teajudo.ui.feed.FeedScreen
import app.teajudo.ui.feed.FeedViewModel
import app.teajudo.ui.feed.PostScreen
import app.teajudo.ui.feed.PostViewModel
import app.teajudo.ui.feed.PublishScreen
import app.teajudo.ui.feed.PublishViewModel
import app.teajudo.ui.feed.SavedScreen
import app.teajudo.ui.feed.SavedViewModel
import app.teajudo.ui.places.PlacesScreen
import app.teajudo.ui.places.PlacesViewModel
import app.teajudo.ui.professional.ProductScreen
import app.teajudo.ui.professional.ProfessionalScreen
import app.teajudo.ui.professional.ProfessionalViewModel
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.ErrorRed
import kotlinx.coroutines.launch

/** Sessão para a navegação: quem está logado e como sair. */
class SessionViewModel(private val auth: AuthRepository) : ViewModel() {
    val user = auth.user

    init {
        // Atualiza o perfil salvo (ex.: verificação profissional); sem rede, vale o que está gravado.
        if (auth.user.value != null) attempt({}) { auth.refreshMe() }
    }

    fun logout() {
        attempt({}) { auth.logout() }
    }
}

/** Telas acessíveis sem sessão. "config" também serve para quem está logado. */
private val AUTH_ROUTES = setOf("landing", "selecao", "cadastro/{role}", "login")

@Composable
fun AppNav(app: AppContainer) {
    val nav = rememberNavController()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val session = viewModel { SessionViewModel(app.auth) }
    val user by session.user.collectAsStateWithLifecycle()
    val loggedIn = user != null
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    // Fixado na primeira composição: o grafo restaurado precisa ser o mesmo.
    val start = rememberSaveable { if (loggedIn) Tab.FEED.route else "landing" }

    LaunchedEffect(loggedIn, route) {
        if (route == null) return@LaunchedEffect
        // "config" só fica sem sessão se veio das telas de entrada (e não após sair ou excluir a conta).
        val public = route in AUTH_ROUTES || route == "config" && nav.previousBackStackEntry?.destination?.route in AUTH_ROUTES
        if (!loggedIn && !public) nav.navigate("landing") { popUpTo(0) }
        else if (loggedIn && route in AUTH_ROUTES) nav.navigate(Tab.FEED.route) { popUpTo(0) }
    }

    fun go(dest: String) = nav.navigate(dest) { launchSingleTop = true }
    val back: () -> Unit = { nav.popBackStack() }

    /** Telas logadas: moldura com barra, menu e navegação inferior. */
    @Composable
    fun Framed(content: @Composable (Modifier) -> Unit) = AppFrame(
        current = Tab.entries.firstOrNull { it.route == route },
        onMenu = { scope.launch { drawer.open() } },
        onTab = { tab -> nav.navigate(tab.route) { popUpTo(Tab.FEED.route); launchSingleTop = true } },
        content = content,
    )

    ModalNavigationDrawer(
        drawerState = drawer,
        // No mapa, arrastar é do mapa e não do menu.
        gesturesEnabled = loggedIn && (route != Tab.REDE.route || drawer.isOpen),
        drawerContent = {
            Menu(
                close = { scope.launch { drawer.close() } },
                go = ::go,
                logout = session::logout,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            NavHost(nav, startDestination = start) {
                composable("landing") { LandingScreen({ go("login") }, { go("selecao") }, { go("config") }) }
                composable("selecao") { UserSelectionScreen({ go("cadastro/${it.name}") }, back) { go("config") } }
                composable("cadastro/{role}") {
                    val role = Role.entries.firstOrNull { r -> r.name == it.arguments?.getString("role") }
                    if (role == null) LaunchedEffect(Unit) { nav.popBackStack() }
                    else SignUpScreen(viewModel { AuthViewModel(app.auth) }, role, back) { go("config") }
                }
                composable("login") { LoginScreen(viewModel { AuthViewModel(app.auth) }, back) { go("config") } }
                composable("config") { SettingsScreen(viewModel { AccountViewModel(app.auth, app.chats) }, back) }

                composable(Tab.FEED.route) {
                    val vm = viewModel { FeedViewModel(app.feed, app.auth) }
                    Framed { m -> FeedScreen(vm, m, { id -> go("post/$id") }, { id -> go("profissional/$id") }) { go("publicar") } }
                }
                composable("publicar") {
                    val vm = viewModel { PublishViewModel(app.feed) }
                    Framed { m -> PublishScreen(vm, m, back) }
                }
                composable("salvos") {
                    val vm = viewModel { SavedViewModel(app.feed) }
                    Framed { m -> SavedScreen(vm, m, back, { id -> go("post/$id") }) { id -> go("profissional/$id") } }
                }
                composable("post/{id}") {
                    val id = it.arguments?.getString("id") ?: return@composable
                    val vm = viewModel { PostViewModel(app.feed, app.auth, id) }
                    val moderation = viewModel { ModerationViewModel(app.auth) }
                    Framed { m -> PostScreen(vm, moderation, m, back) { pro -> go("profissional/$pro") } }
                }
                composable(Tab.CHATS.route) {
                    val vm = viewModel { ChatsViewModel(app.chats, app.professionals, app.auth) }
                    Framed { m -> ChatsScreen(vm, m) { id -> go("chat/$id") } }
                }
                composable("chat/{id}") {
                    val id = it.arguments?.getString("id") ?: return@composable
                    val vm = viewModel { ChatViewModel(app.chats, id) }
                    val moderation = viewModel { ModerationViewModel(app.auth) }
                    Framed { m -> ChatScreen(vm, moderation, m, back) { pro -> go("profissional/$pro") } }
                }
                composable(Tab.REDE.route) {
                    val vm = viewModel { PlacesViewModel(app.places) }
                    Framed { m -> PlacesScreen(vm, m) }
                }
                composable("perfil") {
                    val vm = viewModel { AccountViewModel(app.auth, app.chats) }
                    Framed { m -> ProfileScreen(vm, m, back) { id -> go("chat/$id") } }
                }
                composable("profissional/{id}") {
                    val id = it.arguments?.getString("id") ?: return@composable
                    val vm = viewModel { ProfessionalViewModel(app.professionals, app.chats, id) }
                    Framed { m ->
                        ProfessionalScreen(
                            vm, m, back,
                            onMessage = { chat -> go("chat/$chat") },
                            onProduct = { product -> go("produto/$id/$product") },
                            onPosts = { go(Tab.FEED.route) },
                        )
                    }
                }
                composable("produto/{pro}/{id}") {
                    val pro = it.arguments?.getString("pro") ?: return@composable
                    val id = it.arguments?.getString("id") ?: return@composable
                    val vm = viewModel { ProfessionalViewModel(app.professionals, app.chats, pro) }
                    Framed { m -> ProductScreen(vm, id, m, back) }
                }
                composable("planos") { Framed { m -> PlansScreen(m) } }
            }
            // Depois do NavHost, para ter prioridade sobre o voltar da navegação.
            BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
        }
    }
}

@Composable
private fun Menu(close: () -> Unit, go: (String) -> Unit, logout: () -> Unit) {
    val colors = NavigationDrawerItemDefaults.colors(
        unselectedContainerColor = Blue, unselectedTextColor = Color.White, unselectedIconColor = Color.White,
    )
    fun item(route: String) = { close(); go(route) }
    var confirmLogout by remember { mutableStateOf(false) }
    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text("Sair da conta?") },
        text = { Text("Você precisará entrar de novo com seu e-mail e senha.") },
        confirmButton = { TextButton({ confirmLogout = false; close(); logout() }) { Text("Sair", color = ErrorRed) } },
        dismissButton = { TextButton({ confirmLogout = false }) { Text("Cancelar") } },
    )
    ModalDrawerSheet(drawerContainerColor = Blue) {
        IconButton(close) { Icon(Icons.Filled.Close, "Fechar menu", tint = Color.White) }
        NavigationDrawerItem({ Text("Dados Pessoais") }, false, item("perfil"), icon = { Icon(Icons.Filled.AccountCircle, null) }, colors = colors)
        NavigationDrawerItem({ Text("Publicações salvas") }, false, item("salvos"), icon = { Icon(Icons.Filled.Star, null) }, colors = colors)
        NavigationDrawerItem({ Text("Assinatura") }, false, item("planos"), icon = { Icon(Icons.Filled.Lock, null) }, colors = colors)
        NavigationDrawerItem({ Text("Configurações") }, false, item("config"), icon = { Icon(Icons.Filled.Settings, null) }, colors = colors)
        NavigationDrawerItem(
            { Text("Sair da conta") }, false, { confirmLogout = true },
            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }, colors = colors,
        )
    }
}
