package app.teajudo.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.teajudo.data.Place
import app.teajudo.data.PlaceType
import app.teajudo.data.TeaRepository

private fun PlaceType.color() = when (this) {
    PlaceType.ONG -> Color(0xFFF5B301)
    PlaceType.CLINICA -> Red
    PlaceType.ESCOLA -> Teal
}

@Composable
fun RedeScreen(repo: TeaRepository, modifier: Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<PlaceType?>(null) }
    var openId by rememberSaveable { mutableStateOf<Int?>(null) }
    val places = repo.searchPlaces(type, query)

    Column(modifier) {
        SearchField(query, { query = it }, "Pesquise onde encontrar assistência...")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Todos", type == null) { type = null }
            PlaceType.entries.forEach { t -> Chip(t.label, type == t) { type = t } }
        }
        Text("Rede de Apoio", color = Blue, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(16.dp, 8.dp))
        IllustratedMap(places, Modifier.fillMaxWidth().height(220.dp)) { openId = it.id }
        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(places, key = { it.id }) { place ->
                Row(
                    Modifier.fillMaxWidth().background(Bubble, RoundedCornerShape(12.dp)).clickable { openId = place.id }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LocationOn, place.type.label, tint = place.type.color())
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(place.name, color = Navy, fontWeight = FontWeight.Bold)
                        Text("%.1f Km".format(place.distanceKm), fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
    repo.places.firstOrNull { it.id == openId }?.let { PlaceDialog(it) { openId = null } }
}

/** Mapa desenhado (sem chave de API): fundo verde, duas vias e um marcador por local. */
@Composable
private fun IllustratedMap(places: List<Place>, modifier: Modifier, onPin: (Place) -> Unit) =
    BoxWithConstraints(modifier.background(Color(0xFF3E6B3A))) {
        Canvas(Modifier.fillMaxSize()) {
            val road = Color(0xFFC9A66B)
            drawPath(Path().apply {
                moveTo(0f, size.height * 0.7f)
                cubicTo(size.width * 0.3f, size.height * 0.5f, size.width * 0.6f, size.height * 0.9f, size.width, size.height * 0.4f)
            }, road, style = Stroke(10f))
            drawPath(Path().apply {
                moveTo(size.width * 0.45f, 0f)
                cubicTo(size.width * 0.5f, size.height * 0.4f, size.width * 0.35f, size.height * 0.6f, size.width * 0.55f, size.height)
            }, road, style = Stroke(8f))
            drawCircle(Color(0xFF2F5530), size.minDimension * 0.12f, Offset(size.width * 0.8f, size.height * 0.2f))
        }
        places.forEach { p ->
            IconButton(
                { onPin(p) },
                Modifier.offset(maxWidth * p.x - 24.dp, maxHeight * p.y - 24.dp),
            ) { Icon(Icons.Filled.LocationOn, p.name, tint = p.type.color(), modifier = Modifier.height(36.dp)) }
        }
    }

@Composable
private fun PlaceDialog(place: Place, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun open(intent: Intent) = try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(place.name, color = Blue, fontWeight = FontWeight.Bold)
                Text("%.1f Km · %s".format(place.distanceKm, place.type.label), fontSize = 12.sp, color = Color.Gray)
                Stars(place.rating)
            }
        },
        text = { Text(place.description) },
        confirmButton = {
            NavyButton("Rotas") {
                val label = Uri.encode(place.name)
                open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${place.lat},${place.lng}($label)")))
            }
        },
        dismissButton = { NavyButton("Contato") { open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))) } },
    )
}
