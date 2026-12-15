package app.teajudo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.teajudo.nav.AppNav
import app.teajudo.ui.theme.TeaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as TeaApp).container
        setContent { TeaTheme { AppNav(container) } }
    }
}
