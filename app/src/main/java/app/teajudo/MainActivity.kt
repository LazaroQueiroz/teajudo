package app.teajudo

import androidx.activity.compose.BackHandler
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.teajudo.data.Role
import app.teajudo.data.TeaRepository
import app.teajudo.ui.AppFrame
import app.teajudo.ui.Blue
import app.teajudo.ui.ChatScreen
import app.teajudo.ui.ChatsScreen
import app.teajudo.ui.FeedScreen
import app.teajudo.ui.LandingScreen
import app.teajudo.ui.LoginScreen
import app.teajudo.ui.PlansScreen
import app.teajudo.ui.PostScreen
import app.teajudo.ui.ProductScreen
import app.teajudo.ui.ProfessionalScreen
import app.teajudo.ui.RedeScreen
import app.teajudo.ui.SettingsScreen
import app.teajudo.ui.SignUpScreen
import app.teajudo.ui.Tab
import app.teajudo.ui.TeaTheme
import app.teajudo.ui.UserProfileScreen
import app.teajudo.ui.UserSelectionScreen
import kotlinx.coroutines.launch

/** Guarda o repositório para ele sobreviver a rotações de tela. */
class AppViewModel : ViewModel() { val repo = TeaRepository() }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TeaTheme { App(viewModel<AppViewModel>().repo) } }
    }
}

@Composable
fun App(repo: TeaRepository) {
    val nav = rememberNavController()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val route = nav.currentBackStackEntryAsState().value?.destination?.route

    fun go(dest: String) = nav.navigate(dest) { launchSingleTop = true }
    fun home() = nav.navigate(Tab.FEED.route) { popUpTo(0); launchSingleTop = true }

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
        gesturesEnabled = repo.currentUser != null && (route != Tab.REDE.route || drawer.isOpen),
        drawerContent = { Menu(nav, repo) { scope.launch { drawer.close() } } },
    ) {
        Box(Modifier.fillMaxSize()) {
            NavHost(nav, startDestination = "landing") {
                composable("landing") { LandingScreen({ go("login") }, { go("selecao") }, { go("config") }) }
                composable("selecao") { UserSelectionScreen({ go("cadastro/${it.name}") }, { go("config") }) }
                composable("cadastro/{role}") {
                    val role = Role.valueOf(it.arguments?.getString("role") ?: Role.FAMILIA.name)
                    SignUpScreen(repo, role, ::home, nav::popBackStack) { go("config") }
                }
                composable("login") { LoginScreen(repo, ::home, nav::popBackStack) { go("config") } }
                composable("config") { SettingsScreen(repo, nav::popBackStack) }

                composable(Tab.FEED.route) { Framed { m -> FeedScreen(repo, m) { id -> go("post/$id") } } }
                composable("post/{id}") {
                    val id = it.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                    Framed { m -> PostScreen(repo, id, m, nav::popBackStack) }
                }
                composable(Tab.CHATS.route) { Framed { m -> ChatsScreen(repo, m) { id -> go("chat/$id") } } }
                composable(Tab.REDE.route) { Framed { m -> RedeScreen(repo, m) } }
                composable("chat/{id}") {
                    val id = it.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                    Framed { m -> ChatScreen(repo, id, m, nav::popBackStack) { pro -> go("profissional/$pro") } }
                }
                composable("perfil") { Framed { m -> UserProfileScreen(repo, m, nav::popBackStack) { id -> go("chat/$id") } } }
                composable("profissional/{id}") {
                    val id = it.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                    Framed { m ->
                        ProfessionalScreen(
                            repo, id, m, nav::popBackStack,
                            onMessage = { chat -> go("chat/$chat") },
                            onProduct = { p -> go("produto/$p") },
                            onPosts = { go(Tab.FEED.route) },
                        )
                    }
                }
                composable("produto/{id}") {
                    val id = it.arguments?.getString("id")?.toIntOrNull() ?: return@composable
                    Framed { m -> ProductScreen(repo, id, snackbar, m, nav::popBackStack) }
                }
                composable("planos") { Framed { m -> PlansScreen(repo, snackbar, m) } }
            }
            // Depois do NavHost, para ter prioridade sobre o voltar da navegação.
            BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
        }
    }
}

@Composable
private fun Menu(nav: NavHostController, repo: TeaRepository, close: () -> Unit) {
    val colors = NavigationDrawerItemDefaults.colors(
        unselectedContainerColor = Blue, unselectedTextColor = Color.White, unselectedIconColor = Color.White,
    )
    fun item(route: String) = { close(); nav.navigate(route) { launchSingleTop = true } }
    ModalDrawerSheet(drawerContainerColor = Blue) {
        IconButton(close) { Icon(Icons.Filled.Close, "Fechar menu", tint = Color.White) }
        NavigationDrawerItem({ Text("Dados Pessoais") }, false, item("perfil"), icon = { Icon(Icons.Filled.AccountCircle, null) }, colors = colors)
        NavigationDrawerItem({ Text("Assinatura") }, false, item("planos"), icon = { Icon(Icons.Filled.Lock, null) }, colors = colors)
        NavigationDrawerItem({ Text("Configurações") }, false, item("config"), icon = { Icon(Icons.Filled.Settings, null) }, colors = colors)
        NavigationDrawerItem(
            { Text("Sair da conta") }, false,
            {
                close()
                repo.logout()
                nav.navigate("landing") { popUpTo(0) }
            },
            icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) }, colors = colors,
        )
    }
}
