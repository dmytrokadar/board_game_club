package cz.cvut.fel.dcgi.pan.boardgameclub.map

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.OPENING_HOURS
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val PRAGUE = LatLng(50.0875, 14.4213)

@Composable
fun ClubMapScreen(topBar: @Composable () -> Unit, vm: MapViewModel = koinViewModel()) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val locationAllowed by vm.locationAllowed.collectAsStateWithLifecycle()
    var denied by rememberSaveable { mutableStateOf(false) }

    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val allowed = result.values.any { it }
        denied = !allowed
        vm.onLocationAccess(allowed)
    }

    LifecycleResumeEffect(Unit) {
        vm.onLocationAccess(context.hasLocationAccess())
        onPauseOrDispose { }
    }

    ClubMapContent(
        state = state,
        locationAllowed = locationAllowed,
        snackbar = snackbar,
        topBar = topBar,
        onSelect = vm::select,
        onMyLocation = {
            if (denied && activity?.canAskForLocation() == false) {
                context.openAppSettings()
            } else {
                askLocation.launch(LOCATION_PERMISSIONS)
            }
        },
        onNavigate = { club ->
            if (!context.openDirections(club)) {
                scope.launch { snackbar.showSnackbar("No app on this phone can show the route.") }
            }
        },
    )
}

@Composable
fun ClubMapContent(
    state: Loadable<MapUiState>,
    locationAllowed: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onSelect: (String?) -> Unit,
    onMyLocation: () -> Unit,
    onNavigate: (Club) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        when (state) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(state.message, modifier)
            is Loadable.Ready -> if (state.data.clubs.isEmpty()) {
                EmptyView("No clubs yet", "Clubs will show on the map once they are added.", modifier)
            } else {
                ClubMap(state.data, locationAllowed, onSelect, onMyLocation, onNavigate, modifier)
            }
        }
    }
}

@Composable
private fun ClubMap(
    state: MapUiState,
    locationAllowed: Boolean,
    onSelect: (String?) -> Unit,
    onMyLocation: () -> Unit,
    onNavigate: (Club) -> Unit,
    modifier: Modifier,
) {
    val selected = state.selected
    val camera = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(selected?.position ?: PRAGUE, if (selected != null) 14f else 12f)
    }
    Box(modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = camera,
            properties = MapProperties(isMyLocationEnabled = locationAllowed),
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
            contentPadding = PaddingValues(bottom = if (selected != null) 190.dp else 0.dp),
            onMapClick = { onSelect(null) },
        ) {
            state.clubs.forEach { club ->
                key(club.id) {
                    Marker(
                        state = rememberUpdatedMarkerState(position = club.position),
                        title = club.name,
                        icon = BitmapDescriptorFactory.defaultMarker(
                            if (club.id == selected?.id) BitmapDescriptorFactory.HUE_RED else BitmapDescriptorFactory.HUE_AZURE,
                        ),
                        onClick = {
                            onSelect(club.id)
                            false
                        },
                    )
                }
            }
        }
        if (!locationAllowed) {
            SmallFloatingActionButton(onMyLocation, Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                Icon(Icons.Outlined.MyLocation, "Show me on the map")
            }
        }
        if (selected != null) {
            SelectedClubCard(selected, { onNavigate(selected) }, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}

@Composable
private fun SelectedClubCard(club: Club, onNavigate: () -> Unit, modifier: Modifier) {
    ClubCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(club.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(club.address, style = MaterialTheme.typography.bodyMedium)
            Text(
                OPENING_HOURS,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onNavigate, Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Icon(Icons.Outlined.Directions, null, Modifier.padding(end = 8.dp))
                Text("Navigate")
            }
        }
    }
}

private val Club.position get() = LatLng(lat, lng)
