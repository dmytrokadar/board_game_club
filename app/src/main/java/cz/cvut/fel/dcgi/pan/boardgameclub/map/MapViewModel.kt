package cz.cvut.fel.dcgi.pan.boardgameclub.map

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.MapRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

data class MapUiState(
    val clubs: List<Club>,
    val selected: Club?,
)

class MapViewModel(
    savedStateHandle: SavedStateHandle,
    clubs: ClubRepository,
) : ViewModel() {
    private val selectedId = MutableStateFlow<String?>(savedStateHandle.toRoute<MapRoute>().clubId)

    private val _locationAllowed = MutableStateFlow(false)
    val locationAllowed: StateFlow<Boolean> = _locationAllowed.asStateFlow()

    val state: StateFlow<Loadable<MapUiState>> =
        combine(clubs.clubs(), selectedId) { all, id ->
            MapUiState(all, all.find { it.id == id })
        }.asLoadable(viewModelScope)

    fun select(clubId: String?) {
        selectedId.value = clubId
    }

    fun onLocationAccess(allowed: Boolean) {
        _locationAllowed.value = allowed
    }
}
