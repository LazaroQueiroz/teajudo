package app.teajudo.ui.components

import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.Red
import app.teajudo.ui.theme.AmberDark
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.Teal
import app.teajudo.ui.theme.TealDark
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.teajudo.ui.theme.Yellow

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A marca do Figma: quatro peças coloridas. */
@Composable
fun Logo(size: Dp = 48.dp) {
    val piece = size / 2 - 1.dp
    Column(Modifier.semantics { contentDescription = "Logo TEAjudo" }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(piece).background(Yellow, RoundedCornerShape(4.dp)))
            Box(Modifier.size(piece).background(Red, RoundedCornerShape(4.dp)))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.size(piece).background(Teal, RoundedCornerShape(4.dp)))
            Box(Modifier.size(piece).background(Color.White, RoundedCornerShape(4.dp)))
        }
    }
}

@Composable
fun Brand(subtitle: String? = null) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Logo(40.dp)
    Text("TEAjudo", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    if (subtitle != null) Text(subtitle, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center)
}

/** Faixa amarela/verde/vermelha que o Figma põe acima da barra de navegação. */
@Composable
fun Stripe() = Row(Modifier.fillMaxWidth().height(4.dp)) {
    listOf(Yellow, Teal, Red).forEach { Box(Modifier.weight(1f).height(4.dp).background(it)) }
}

enum class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    FEED("feed", "Início", Icons.Filled.Home),
    CHATS("chats", "Comunidades", Icons.Filled.Face),
    REDE("rede", "Rede de apoio", Icons.Filled.LocationOn),
}

/** Moldura das telas logadas: barra azul com menu, conteúdo, faixa e navegação inferior. */
@Composable
fun AppFrame(
    current: Tab?,
    onMenu: () -> Unit,
    onTab: (Tab) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    // Paisagem em telas de detalhe (conversa, publicação): sem barras, para sobrar altura; a tela tem o próprio Voltar.
    val compact = current == null && androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    Scaffold(
    topBar = {
        if (!compact) Row(
            Modifier.fillMaxWidth().background(Blue).statusBarsPadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(bottom = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, "Abrir menu", tint = Color.White) }
            Text("TEAjudo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            Logo(24.dp)
        }
    },
    bottomBar = {
        if (!compact) Column {
            Stripe()
            NavigationBar(containerColor = Blue) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = { onTab(tab) },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue, indicatorColor = Color.White,
                            unselectedIconColor = Color.White,
                            selectedTextColor = Color.White, unselectedTextColor = Color.White,
                        ),
                    )
                }
            }
        }
    },
) { padding -> content(Modifier.padding(padding).consumeWindowInsets(padding)) }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, hint: String) = OutlinedTextField(
    value, onChange,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    placeholder = { Text(hint, maxLines = 1) },
    leadingIcon = { Icon(Icons.Filled.Search, null) },
    singleLine = true,
    shape = RoundedCornerShape(24.dp),
)

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected, onClick, { Text(label) },
    leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null, // não depender só da cor
    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Navy, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White),
)

/** Avatar com as iniciais; a cor vem do nome, para cada pessoa ter sempre a mesma. */
@Composable
fun Avatar(name: String, size: Dp = 40.dp) {
    val colors = listOf(Blue, TealDark, ErrorRed, Navy, AmberDark)
    val initials = name.split(" ").filter { it.firstOrNull()?.isUpperCase() == true }.take(2).joinToString("") { it.take(1) }
    Box(
        Modifier.size(size).background(colors[Math.floorMod(name.hashCode(), colors.size)], CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = with(LocalDensity.current) { (size * 0.38f).toSp() }) } // toSp: não cresce com a fonte do sistema, senão estoura o círculo
}

@Composable
fun NavyButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = Button(
    onClick, modifier.heightIn(min = 48.dp), enabled, colors = ButtonDefaults.buttonColors(containerColor = Navy),
    border = BorderStroke(1.dp, Color.White), // sem ela o botão some quando está sobre o fundo azul
) { Text(text) }

@Composable
fun BackLink(onClick: () -> Unit) = Box(
    Modifier
        .semantics { contentDescription = "Voltar" }
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp).padding(12.dp),
    contentAlignment = Alignment.Center,
) { Text("← Voltar", Modifier.clearAndSetSemantics { }, color = Color.White, fontSize = 16.sp) } // a seta é só decoração

/** Retângulo no lugar das fotos do protótipo (o app ainda não carrega imagens). */
@Composable
fun ImagePlaceholder(label: String, modifier: Modifier = Modifier) = Box(
    modifier.background(Brush, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center,
) { Text(label, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp)) }

private val Brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Blue, TealDark))

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h).width(h))

fun brl(cents: Int): String = "R$ %.2f".format(java.util.Locale.forLanguageTag("pt-BR"), cents / 100.0)

@Composable
fun BlueHeader(onBack: () -> Unit, content: @Composable () -> Unit) =
    Column(Modifier.fillMaxWidth().background(Blue), horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onBack, Modifier.align(Alignment.Start)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) }
        Box(Modifier.padding(bottom = 16.dp)) { content() }
    }
