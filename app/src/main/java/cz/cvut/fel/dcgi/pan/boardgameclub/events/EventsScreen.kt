package cz.cvut.fel.dcgi.pan.boardgameclub.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val START = DateTimeFormatter.ofPattern("EEE, MMM d • HH:mm", Locale.ENGLISH)

@Composable
fun EventsScreen(
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    vm: EventsViewModel = koinViewModel(),
) {
    val events by vm.events.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()

    EventsContent(events, filter, topBar, onFilter = vm::onFilter, onOpen = onOpen)
}

@Composable
fun EventsContent(
    events: Loadable<List<EventRow>>,
    filter: EventFilter,
    topBar: @Composable () -> Unit,
    onFilter: (EventFilter) -> Unit,
    onOpen: (String) -> Unit,
) {
    Scaffold(topBar = topBar) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            item { ScreenTitle("Events", "Find game nights, campaigns and tournaments in our clubs.") }
            item { SectionTitle("Filter events") }
            item { EventFilterChips(filter, onFilter) }
            item { SectionTitle("Upcoming Events") }
            when (events) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(events.message) }
                is Loadable.Ready -> {
                    if (events.data.isEmpty()) {
                        item {
                            EmptyView(
                                "No events found",
                                if (filter == EventFilter.All) "New events will appear here." else "Try another filter.",
                                icon = Icons.Outlined.EventBusy,
                            )
                        }
                    }
                    items(events.data, key = { it.event.id }) { (event, clubName) ->
                        ClubListItem(
                            title = event.title,
                            line1 = event.startAt?.toLocalDateTime()?.format(START),
                            line2 = clubName,
                            imageUrl = event.imageUrl,
                            modifier = Modifier.animateItem(),
                            onClick = { onOpen(event.id) },
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventFilterChips(selected: EventFilter, onFilter: (EventFilter) -> Unit) {
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EventFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilter(filter) },
                label = { Text(filter.label) },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}
