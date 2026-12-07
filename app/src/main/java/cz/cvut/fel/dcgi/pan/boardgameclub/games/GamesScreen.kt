package cz.cvut.fel.dcgi.pan.boardgameclub.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun GamesScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    vm: GamesViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val games by vm.games.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val genre by vm.genre.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    GamesContent(
        games = games,
        query = query,
        genre = genre,
        favourites = profile?.favoriteGameIds.orEmpty().toSet(),
        snackbar = snackbar,
        topBar = topBar,
        onQuery = vm::onQuery,
        onGenre = vm::onGenre,
        onOpen = onOpen,
        onFavourite = { id, favourite -> profile?.let { vm.setFavorite(it.uid, id, favourite) } },
    )
}

@Composable
fun GamesContent(
    games: Loadable<List<Game>>,
    query: String,
    genre: String,
    favourites: Set<String>,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onQuery: (String) -> Unit,
    onGenre: (String) -> Unit,
    onOpen: (String) -> Unit,
    onFavourite: (String, Boolean) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            item { ScreenTitle("Club Library", "Browse the shared club catalogue and borrow games for your next session.") }
            item { SearchField(query, onQuery) }
            item { SectionTitle("Filter catalogue") }
            item { GenreChips(genre, onGenre) }
            item { SectionTitle("Available Games") }
            when (games) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(games.message) }
                is Loadable.Ready -> {
                    if (games.data.isEmpty()) {
                        item { EmptyView("No games found", "Try another name or genre.", icon = Icons.Outlined.SearchOff) }
                    }
                    items(games.data, key = { it.id }) { game ->
                        val favourite = game.id in favourites
                        ClubListItem(
                            title = game.name,
                            line1 = if (game.available) "Available" else "Borrowed",
                            line2 = game.genre,
                            imageUrl = game.imageUrl,
                            modifier = Modifier.animateItem(),
                            onClick = { onOpen(game.id) },
                        ) {
                            FavouriteButton(game.name, favourite) { onFavourite(game.id, it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text("Search games or genres") },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun GenreChips(selected: String, onGenre: (String) -> Unit) {
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GENRES.forEach { genre ->
            FilterChip(
                selected = genre == selected,
                onClick = { onGenre(genre) },
                label = { Text(genre) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
fun FavouriteButton(name: String, favourite: Boolean, onChange: (Boolean) -> Unit) {
    IconToggleButton(checked = favourite, onCheckedChange = onChange) {
        Icon(
            if (favourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            if (favourite) "Remove $name from My Collection" else "Add $name to My Collection",
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private val previewGames = listOf(
    Game("catan", "Catan", "Strategy", minPlayers = 3, maxPlayers = 4, playTimeMinutes = 90),
    Game("azul", "Azul", "Strategy", available = false),
    Game("codenames", "Codenames", "Party"),
)

@Preview(showBackground = true)
@Composable
private fun PreviewGames() {
    ClubTheme {
        GamesContent(Loadable.Ready(previewGames), "", ALL_GENRES, setOf("catan"), SnackbarHostState(), {}, {}, {}, {}, { _, _ -> })
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewNoMatch() {
    ClubTheme {
        GamesContent(Loadable.Ready(emptyList()), "xyz", "Party", emptySet(), SnackbarHostState(), {}, {}, {}, {}, { _, _ -> })
    }
}
