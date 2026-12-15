package app.teajudo.ui.places

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.teajudo.data.PlaceRepository
import app.teajudo.model.Place
import app.teajudo.model.PlaceType
import app.teajudo.model.filterPlaces
import app.teajudo.ui.components.attempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class PlacesUi(
    val query: String = "",
    val type: PlaceType? = null,
    val maxKm: Int? = null,
    val places: List<Place> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class PlacesViewModel(private val repo: PlaceRepository) : ViewModel() {
    private val ui = MutableStateFlow(PlacesUi())
    val state = combine(ui, repo.places) { s, all -> s.copy(places = filterPlaces(all, s.type, s.query, s.maxKm)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlacesUi())

    init {
        refresh()
    }

    fun refresh() {
        ui.update { it.copy(loading = true, error = null) }
        attempt({ error -> ui.update { it.copy(loading = false, error = error) } }) {
            repo.refresh()
            ui.update { it.copy(loading = false) }
        }
    }

    fun onQuery(query: String) = ui.update { it.copy(query = query) }
    fun onType(type: PlaceType?) = ui.update { it.copy(type = type) }
    fun onMaxKm(km: Int?) = ui.update { it.copy(maxKm = km) }
}
