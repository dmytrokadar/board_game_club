package cz.cvut.fel.dcgi.pan.boardgameclub.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun GameDetailScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onOpenMap: (String) -> Unit,
    vm: GameDetailViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    GameDetailContent(
        state = state,
        favourites = profile?.favoriteGameIds.orEmpty().toSet(),
        snackbar = snackbar,
        topBar = topBar,
        onFavourite = { favourite -> profile?.let { vm.setFavorite(it.uid, favourite) } },
        onOpenMap = onOpenMap,
    )
}

@Composable
fun GameDetailContent(
    state: Loadable<GameDetailUiState>,
    favourites: Set<String>,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onFavourite: (Boolean) -> Unit,
    onOpenMap: (String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        when (state) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(state.message, modifier)
            is Loadable.Ready -> {
                val game = state.data.game
                if (game == null) {
                    EmptyView("Game not found", "It may have been removed from the library.", modifier)
                } else {
                    GameDetail(game, game.id in favourites, state.data.clubs, onFavourite, onOpenMap, modifier)
                }
            }
        }
    }
}

@Composable
private fun GameDetail(
    game: Game,
    favourite: Boolean,
    clubs: List<Club>,
    onFavourite: (Boolean) -> Unit,
    onOpenMap: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(game.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(game.genre, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FavouriteButton(game.name, favourite, onFavourite)
        }
        GameImage(game)
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            InfoPill(Icons.Outlined.Group, "${game.minPlayers}-${game.maxPlayers} players")
            InfoPill(Icons.Outlined.Schedule, "${game.playTimeMinutes} min")
        }
        Text(game.description, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
        SectionTitle("Available in")
        if (clubs.isEmpty()) {
            Text("No club has this game right now.", Modifier.padding(horizontal = 16.dp))
        }
        clubs.forEach { club ->
            ClubListItem(
                title = club.name,
                line1 = club.address,
                line2 = club.openingHours,
                imageUrl = null,
                onClick = { onOpenMap(club.id) },
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Show ${club.name} on the map")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun InfoPill(icon: ImageVector, text: String) {
    Surface(shape = RoundedCornerShape(8.dp)) {
        Row(
            Modifier.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun GameImage(game: Game) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .height(200.dp)
        .clip(RoundedCornerShape(12.dp))
    if (game.imageUrl.isNullOrBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
    } else {
        AsyncImage(game.imageUrl, game.name, modifier, contentScale = ContentScale.Crop)
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewGameDetail() {
    val game = Game(
        "catan", "Catan", "Strategy",
        "Trade, build and settle the island of Catan.",
        minPlayers = 3, maxPlayers = 4, playTimeMinutes = 90, clubIds = listOf("karlovo"),
    )
    val club = Club("karlovo", "Gaming Club - Karlovo náměstí", "Karlovo náměstí 13, Praha", openingHours = "Mon-Sun 10:00-23:00")
    ClubTheme {
        GameDetailContent(Loadable.Ready(GameDetailUiState(game, listOf(club))), setOf("catan"), SnackbarHostState(), {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewGameMissing() {
    ClubTheme {
        GameDetailContent(Loadable.Ready(GameDetailUiState(null, emptyList())), emptySet(), SnackbarHostState(), {}, {}, {})
    }
}
