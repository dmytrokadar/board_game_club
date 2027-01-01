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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.OPENING_HOURS
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.push.rememberNotificationPermission
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.Choice
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ChoiceDialog
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

@Composable
fun GameDetailScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onOpenMap: (String) -> Unit,
    vm: GameDetailViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    val askForNotifications = rememberNotificationPermission()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    GameDetailContent(
        state = state,
        favourites = profile?.favoriteGameIds.orEmpty().toSet(),
        saving = saving,
        snackbar = snackbar,
        topBar = topBar,
        onFavourite = { favourite -> profile?.let { vm.setFavorite(it.uid, favourite) } },
        onBorrow = { clubId ->
            askForNotifications()
            vm.borrow(clubId)
        },
        onCancelPickup = vm::cancelPickup,
        onOpenMap = onOpenMap,
    )
}

@Composable
fun GameDetailContent(
    state: Loadable<GameDetailUiState>,
    favourites: Set<String>,
    saving: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onFavourite: (Boolean) -> Unit,
    onBorrow: (String) -> Unit,
    onCancelPickup: (Loan) -> Unit,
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
                    GameDetail(
                        game, game.id in favourites, state.data, saving,
                        onFavourite, onBorrow, onCancelPickup, onOpenMap, modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameDetail(
    game: Game,
    favourite: Boolean,
    state: GameDetailUiState,
    saving: Boolean,
    onFavourite: (Boolean) -> Unit,
    onBorrow: (String) -> Unit,
    onCancelPickup: (Loan) -> Unit,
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
        if (state.loan != null) {
            MyLoan(state.loan, state.pickupClub, saving, onCancelPickup)
        } else {
            BorrowButton(game, state.clubs, saving, onBorrow)
        }
        SectionTitle("Available in")
        if (state.clubs.isEmpty()) {
            Text("No club has this game right now.", Modifier.padding(horizontal = 16.dp))
        }
        state.clubs.forEach { club ->
            ClubListItem(
                title = club.name,
                line1 = club.address,
                line2 = OPENING_HOURS,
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
private fun BorrowButton(game: Game, clubs: List<Club>, saving: Boolean, onBorrow: (String) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }

    Button(
        onClick = { choosing = true },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
        enabled = game.available && clubs.isNotEmpty() && !saving,
    ) {
        Text(
            when {
                !game.available -> "Borrowed"
                saving -> "Saving..."
                else -> "Reserve for pickup"
            },
        )
    }

    if (choosing) {
        ChoiceDialog(
            title = "Where will you pick it up?",
            choices = clubs.map { Choice(it.id, it.name, OPENING_HOURS, selected = false) },
            onChoose = onBorrow,
            onDismiss = { choosing = false },
        )
    }
}

@Composable
private fun MyLoan(loan: Loan, club: Club?, saving: Boolean, onCancelPickup: (Loan) -> Unit) {
    val reserved = loan.status == Loan.STATUS_RESERVED
    ClubCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (reserved) "Reserved for you" else "You have this game",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (reserved && club != null) Text("Pick it up at ${club.name}", style = MaterialTheme.typography.bodyMedium)
            loan.dueAt?.let {
                Text("Return it by ${it.toLocalDateTime().format(DAY)}", style = MaterialTheme.typography.bodyMedium)
            }
            if (reserved) {
                OutlinedButton(
                    onClick = { onCancelPickup(loan) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
                    enabled = !saving,
                ) { Text("Cancel pickup") }
            }
        }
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
