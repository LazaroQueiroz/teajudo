package app.teajudo.ui.places

import org.osmdroid.util.BoundingBox
import androidx.compose.runtime.remember
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.widget.Toast
import java.util.Locale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.teajudo.R
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.model.CENTER_LAT
import app.teajudo.model.CENTER_LNG
import app.teajudo.model.Place
import app.teajudo.model.PlaceType
import app.teajudo.model.distanceKm
import app.teajudo.ui.components.plural
import app.teajudo.ui.components.NavyButton
import app.teajudo.ui.components.SearchField
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.AmberDark
import app.teajudo.ui.theme.Bubble
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.TealDark
import app.teajudo.ui.theme.TextGray

// Cores com >= 3:1 sobre o balão (o amarelo do Figma dá 1,6:1); o tipo também vai por ícone e texto.
private fun PlaceType.color() = when (this) {
    PlaceType.NGO -> AmberDark
    PlaceType.CLINIC -> ErrorRed
    PlaceType.SCHOOL -> TealDark
}

private fun PlaceType.icon() = when (this) {
    PlaceType.NGO -> Icons.Filled.Favorite
    PlaceType.CLINIC -> Icons.Filled.Add
    PlaceType.SCHOOL -> Icons.Filled.Star
}

private fun PlaceType.singular() = when (this) {
    PlaceType.NGO -> "ONG"
    PlaceType.CLINIC -> "Clínica"
    PlaceType.SCHOOL -> "Escola"
}

/** Sem GPS a distância é sempre do centro fixo; o texto diz isso. */
private fun Place.subtitle() = "%s · %s km do centro".format(type.singular(), "%.1f".format(Locale.forLanguageTag("pt-BR"), distanceKm))

@Composable
private fun PlaceChip(label: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected, onClick, { Text(label, maxLines = 1) },
    leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }) else null,
    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Navy, selectedLabelColor = Color.White, selectedLeadingIconColor = Color.White),
)

@Composable
fun PlacesScreen(vm: PlacesViewModel, modifier: Modifier) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf<PlaceType?>(null) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var maxKm by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(query) { vm.onQuery(query) }
    LaunchedEffect(type) { vm.onType(type) }
    LaunchedEffect(maxKm) { vm.onMaxKm(maxKm) }
    val places = ui.places

    // Paisagem: mapa ocupa a altura toda ao lado; nunca aninhar rolagem vertical com altura infinita no mapa (bug 1865d88).
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val clear = { query = ""; type = null; maxKm = null }
    val map = @Composable { m: Modifier ->
        Box(m) {
            RealMap(places, Modifier.fillMaxSize()) { openId = it.id }
            // Cartão opaco no rodapé do mapa: não mistura com rótulos nem cobre os pins do topo.
            val empty = places.isEmpty() && !ui.loading && ui.error == null
            if (ui.loading || empty) Surface(
                // Largura total menos margens, acima da atribuição do OSM: o texto tem espaço e o cartão fica baixo.
                Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 36.dp),
                shape = RoundedCornerShape(12.dp), color = Color.White, shadowElevation = 4.dp,
            ) {
                Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        ui.loading -> CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp))
                        else -> {
                            Text("Nenhum local com esses filtros.", color = TextGray, fontSize = 14.sp, modifier = Modifier.weight(1f, fill = false).padding(vertical = 8.dp))
                            if (query.isNotEmpty() || type != null || maxKm != null) TextButton(clear) { Text("Limpar") }
                        }
                    }
                }
            }
        }
    }
    val errorBar = @Composable {
        // Faixa, não cartão sobre o mapa: não cobre pins e o texto usa a largura toda.
        ui.error?.let { err ->
            Row(Modifier.fillMaxWidth().background(Bubble).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(err, color = ErrorRed, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Assertive })
                TextButton(vm::refresh) { Text("Tentar de novo") }
            }
        }
    }
    val controls = @Composable {
        SearchField(query, { query = it }, "Buscar locais de apoio")
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlaceChip("Todos", type == null) { type = null }
            PlaceType.entries.forEach { t -> PlaceChip(t.label, type == t) { type = if (type == t) null else t } }
            listOf(2, 5).forEach { km -> PlaceChip("Até $km km", maxKm == km) { maxKm = if (maxKm == km) null else km } }
        }
        Text(
            if (places.isEmpty()) "Nenhum local" else "${plural(places.size, "local", "locais")} · do centro",
            color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(16.dp, 4.dp),
        )
    }
    val rows: LazyListScope.() -> Unit = {
        items(places, key = { it.id }) { place ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(Bubble, RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Ver detalhes", role = Role.Button) { openId = place.id }
                    .padding(10.dp).semantics(mergeDescendants = true) { },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(place.type.icon(), null, tint = place.type.color())
                Column(Modifier.padding(start = 8.dp)) {
                    Text(place.name, color = Navy, fontWeight = FontWeight.Bold)
                    Text(place.subtitle(), fontSize = 14.sp, color = TextGray)
                }
            }
        }
    }
    val list = @Composable { m: Modifier ->
        LazyColumn(m.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { rows() }
    }
    if (landscape) Column(modifier) { errorBar(); Row(Modifier.weight(1f)) {
        map(Modifier.weight(1f).fillMaxHeight())
        // Um único scroll: busca e filtros saem da tela junto com a lista, em vez de sobrar ~150px para ela.
        LazyColumn(
            Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Column { controls() } }
            rows()
        }
    } } else Column(modifier) {
        errorBar()
        controls()
        map(Modifier.fillMaxWidth().weight(1.3f))
        list(Modifier.weight(1f))
    }
    places.firstOrNull { it.id == openId }?.let { PlaceDialog(it) { openId = null } }
}

/** OpenStreetMap: não precisa de chave de API, mas precisa de internet para baixar o mapa. */
@Composable
private fun RealMap(places: List<Place>, modifier: Modifier, onPin: (Place) -> Unit) = Box(
    modifier.clipToBounds().clearAndSetSemantics { contentDescription = "Mapa com ${plural(places.size, "local", "locais")}." },
) {
    // Só reenquadra quando o resultado muda, para não desfazer o arraste do usuário.
    var framed by remember { mutableStateOf<List<String>?>(null) }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            Configuration.getInstance().userAgentValue = context.packageName
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                isTilesScaledToDpi = true
                controller.setZoom(13.0)
                controller.setCenter(GeoPoint(CENTER_LAT, CENTER_LNG))
            }
        },
        update = { map ->
            map.overlays.clear()
            places.forEach { place ->
                map.overlays += Marker(map).apply {
                    position = GeoPoint(place.lat, place.lng)
                    title = place.name
                    icon = map.context.getDrawable(R.drawable.ic_pin)!!.mutate().apply { setTint(place.type.color().toArgb()) }
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ -> onPin(place); true }
                }
            }
            val ids = places.map { it.id }
            if (ids != framed && places.isNotEmpty()) {
                framed = ids
                map.addOnFirstLayoutListener { _, _, _, _, _ -> map.frame(places) }
                if (map.isLayoutOccurred) map.frame(places)
            }
            map.invalidate()
        },
        onRelease = { it.onDetach() },
    )
    Text(
        "© OpenStreetMap", fontSize = 12.sp, color = Color.Black,
        modifier = Modifier.align(Alignment.BottomEnd).background(Color.White.copy(alpha = 0.8f)).padding(horizontal = 4.dp),
    )
}

private fun MapView.frame(places: List<Place>) {
    val points = places.map { GeoPoint(it.lat, it.lng) }
    val box = BoundingBox.fromGeoPoints(points)
    val border = (48 * resources.displayMetrics.density).toInt()
    // Mapa menor que as margens (paisagem, teclado aberto) faz o osmdroid calcular zoom inválido e travar o app.
    if (points.size == 1 || minOf(width, height) <= 2 * border) {
        controller.setZoom(if (points.size == 1) 15.0 else 13.0)
        controller.setCenter(box.centerWithDateLine)
    } else zoomToBoundingBox(box, false, border)
}

@Composable
private fun PlaceDialog(place: Place, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun open(intent: Intent) = try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Nenhum aplicativo disponível para isso.", Toast.LENGTH_LONG).show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(place.name, color = Blue, fontWeight = FontWeight.Bold)
                Text(place.subtitle(), fontSize = 14.sp, lineHeight = 20.sp, color = TextGray)
                Text(place.address, fontSize = 14.sp, lineHeight = 20.sp, color = TextGray)
            }
        },
        text = { Text(place.description) },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val routes = {
                    val destination = Uri.encode("${place.address}, Campina Grande - PB")
                    open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${place.lat},${place.lng}?q=$destination")))
                }
                if (place.phone == null) NavyButton("Rotas", onClick = routes)
                else {
                    OutlinedButton(routes) { Text("Rotas") }
                    NavyButton("Ligar") { open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${place.phone}"))) }
                }
            }
        },
        dismissButton = { TextButton(onDismiss) { Text("Fechar") } },
    )
}
