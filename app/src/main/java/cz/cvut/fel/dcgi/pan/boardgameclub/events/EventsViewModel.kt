package cz.cvut.fel.dcgi.pan.boardgameclub.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class EventFilter(val label: String) {
    All("All"),
    GameNight("Game night"),
    Campaign("Campaign"),
    Tournament("Tournament"),
    ThisWeek("This week"),
}

/** An event and the name of its club, as the list shows them. */
data class EventRow(val event: ClubEvent, val clubName: String)

/** True until the event ends, so one that is going on now is still listed. */
fun ClubEvent.isUpcoming(now: LocalDateTime): Boolean {
    val end = (endAt ?: startAt)?.toLocalDateTime() ?: return false
    return end > now
}

fun ClubEvent.matches(filter: EventFilter, now: LocalDateTime): Boolean = when (filter) {
    EventFilter.All -> true
    EventFilter.ThisWeek -> {
        val sunday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        startAt != null && !startAt.toLocalDateTime().toLocalDate().isAfter(sunday)
    }
    else -> category == filter.label
}

class EventsViewModel(events: EventRepository, clubs: ClubRepository) : ViewModel() {
    private val _filter = MutableStateFlow(EventFilter.All)
    val filter: StateFlow<EventFilter> = _filter.asStateFlow()

    private val upcoming = combine(events.events(), clubs.clubs()) { all, clubs ->
        val names = clubs.associate { it.id to it.name }
        val now = LocalDateTime.now()
        all.filter { it.isUpcoming(now) }.map { EventRow(it, names[it.clubId].orEmpty()) }
    }.asLoadable(viewModelScope)

    val events: StateFlow<Loadable<List<EventRow>>> = combine(upcoming, _filter) { all, filter ->
        if (all is Loadable.Ready) {
            val now = LocalDateTime.now()
            Loadable.Ready(all.data.filter { it.event.matches(filter, now) })
        } else {
            all
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Loadable.Loading)

    fun onFilter(value: EventFilter) {
        _filter.value = value
    }
}
