package app.teajudo.ui

import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Cores tiradas do Figma "TEAjudo - Oficial".
val Blue = Color(0xFF0E6FE0)
val Navy = Color(0xFF0A2F6B)
val Yellow = Color(0xFFFFD21F)
val Red = Color(0xFFE53935)
val Teal = Color(0xFF2EB67D)
val TextGray = Color(0xFF5F6368) // 4,5:1 ou mais no branco e nos balões
val Bubble = Color(0xFFEDEFF3)
val MyBubble = Color(0xFFD6E8FF)

@Composable
fun TeaTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = lightColorScheme(primary = Blue, secondary = Navy, tertiary = Yellow, background = Color.White),
    content = content,
)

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
    if (subtitle != null) Text(subtitle, color = Yellow, fontSize = 16.sp, textAlign = TextAlign.Center)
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
) = Scaffold(
    topBar = {
        Row(
            Modifier.fillMaxWidth().background(Blue).padding(top = 28.dp, bottom = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, "Abrir menu", tint = Color.White) }
            Text("TEAjudo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            Logo(24.dp)
        }
    },
    bottomBar = {
        Column {
            Stripe()
            NavigationBar(containerColor = Blue) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = { onTab(tab) },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label) },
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
    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Navy, selectedLabelColor = Color.White),
)

/** Avatar com as iniciais; a cor vem do nome, para cada pessoa ter sempre a mesma. */
@Composable
fun Avatar(name: String, size: Dp = 40.dp) {
    val colors = listOf(Blue, Teal, Red, Navy, Color(0xFFF59E0B))
    val initials = name.split(" ").filter { it.firstOrNull()?.isUpperCase() == true }.take(2).joinToString("") { it.take(1) }
    Box(
        Modifier.size(size).background(colors[Math.floorMod(name.hashCode(), colors.size)], CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.38f).sp) }
}

@Composable
fun Stars(count: Int) = Row(Modifier.semantics { contentDescription = "$count de 5 estrelas" }) {
    repeat(5) { Icon(Icons.Filled.Star, null, tint = if (it < count) Color(0xFFF5B301) else Bubble, modifier = Modifier.size(18.dp)) }
}

@Composable
fun NavyButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Button(
    onClick, modifier, colors = ButtonDefaults.buttonColors(containerColor = Navy),
) { Text(text) }

@Composable
fun BackLink(onClick: () -> Unit) = Text(
    "← voltar", color = Color.White,
    modifier = Modifier.clickable(onClick = onClick).padding(12.dp),
)

/** Retângulo no lugar das fotos do protótipo (o app ainda não carrega imagens). */
@Composable
fun ImagePlaceholder(label: String, modifier: Modifier = Modifier) = Box(
    modifier.background(Brush, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center,
) { Text(label, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp)) }

private val Brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Blue, Teal))

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h).width(h))

fun brl(value: Double): String = "R$ %.2f".format(java.util.Locale.forLanguageTag("pt-BR"), value)
