package app.teajudo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
