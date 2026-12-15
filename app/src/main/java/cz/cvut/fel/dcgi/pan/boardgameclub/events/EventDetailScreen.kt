package cz.cvut.fel.dcgi.pan.boardgameclub.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

@Composable
fun EventDetailScreen(
    topBar: @Composable () -> Unit,
    onOpenMap: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    vm: EventDetailViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val joining by vm.joining.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    EventDetailContent(state, joining, snackbar, topBar, vm::join, vm::leave, onOpenMap, onOpenGame)
}

@Composable
fun EventDetailContent(
    state: Loadable<EventDetailUiState>,
    joining: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onOpenMap: (String) -> Unit,
    onOpenGame: (String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        when (state) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(state.message, modifier)
            is Loadable.Ready -> {
                val event = state.data.event
                if (event == null) {
                    EmptyView("Event not found", "It may have been cancelled.", modifier)
                } else {
                    EventDetail(event, state.data, joining, onJoin, onLeave, onOpenMap, onOpenGame, modifier)
                }
            }
        }
    }
}

@Composable
private fun EventDetail(
    event: ClubEvent,
    state: EventDetailUiState,
    joining: Boolean,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onOpenMap: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ClubCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Column {
                Column(Modifier.padding(16.dp)) {
                    Text(event.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(event.category, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!event.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        event.imageUrl, null, Modifier.fillMaxWidth().height(188.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                Text(
                    event.description,
                    Modifier.padding(start = 16.dp, end = 16.dp, top = if (event.imageUrl.isNullOrBlank()) 0.dp else 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Participants(event, state.joined, joining, onJoin, onLeave)
            }
        }

        SectionTitle("When & Where")
        ClubListItem(
            title = state.club?.name ?: "Place to be announced",
            line1 = state.club?.address,
            line2 = event.timeText(),
            imageUrl = null,
            onClick = state.club?.let { { onOpenMap(it.id) } },
        ) {
            if (state.club != null) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Show ${state.club.name} on the map")
            }
        }

        if (state.games.isNotEmpty()) {
            SectionTitle("Games")
            state.games.forEach { game ->
                ClubListItem(
                    title = game.name,
                    line1 = game.genre,
                    line2 = "${game.minPlayers}-${game.maxPlayers} players",
                    imageUrl = game.imageUrl,
                    onClick = { onOpenGame(game.id) },
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Participants(event: ClubEvent, joined: Boolean, joining: Boolean, onJoin: () -> Unit, onLeave: () -> Unit) {
    val over = !event.isUpcoming(LocalDateTime.now())
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Group, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(event.participantsText(joined), style = MaterialTheme.typography.labelLarge)
        }
        val buttonModifier = Modifier.fillMaxWidth().height(48.dp)
        if (joined && !over) {
            OutlinedButton(onLeave, buttonModifier) { Text("Leave event") }
        } else {
            Button(onJoin, buttonModifier, enabled = !over && !event.full && !joining) {
                Text(
                    when {
                        over -> "This event is over"
                        event.full -> "Event is full"
                        joining -> "Joining..."
                        else -> "Join event"
                    },
                )
            }
        }
    }
}

private fun ClubEvent.participantsText(joined: Boolean): String {
    val going = if (maxParticipants > 0) "${participantIds.size} of $maxParticipants places taken" else "${participantIds.size} going"
    return if (joined) "$going, including you" else going
}

private fun ClubEvent.timeText(): String? {
    val start = startAt?.toLocalDateTime() ?: return null
    val end = endAt?.toLocalDateTime()
    return "${start.format(DAY)} • ${start.format(TIME)}" + if (end != null) " - ${end.format(TIME)}" else ""
}
