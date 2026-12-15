package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.ReservationEditRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

const val CANCEL_HOURS = 24L

/** A reservation can be cancelled only until [CANCEL_HOURS] before its start. */
fun Reservation.canCancel(now: LocalDateTime = LocalDateTime.now()): Boolean {
    val start = startAt?.toLocalDateTime() ?: return false
    return !start.isBefore(now.plusHours(CANCEL_HOURS))
}

class EditReservationViewModel private constructor(
    private val id: String,
    reservations: ReservationRepository,
    clubs: ClubRepository,
    games: GameRepository,
) : ReservationFormViewModel(reservations, clubs, games, editedId = id) {

    constructor(
        savedStateHandle: SavedStateHandle,
        reservations: ReservationRepository,
        clubs: ClubRepository,
        games: GameRepository,
    ) : this(savedStateHandle.toRoute<ReservationEditRoute>().id, reservations, clubs, games)

    /** The reservation as it is saved now; null when it does not exist. */
    val original: StateFlow<Loadable<Reservation?>> = reservations.reservation(id).asLoadable(viewModelScope)

    /** The form as it was prefilled; null until then. Cancel leaves the screen, so the changes are simply lost. */
    private val _prefilled = MutableStateFlow<ReservationForm?>(null)
    val prefilled: StateFlow<ReservationForm?> = _prefilled.asStateFlow()

    private val _done = Channel<Unit>(Channel.CONFLATED)
    val done: Flow<Unit> = _done.receiveAsFlow()

    init {
        viewModelScope.launch {
            // Only once: a later change from the server must not overwrite what the user is typing.
            val form = combine(original, options) { saved, options ->
                val reservation = (saved as? Loadable.Ready)?.data
                val loaded = (options as? Loadable.Ready)?.data
                if (reservation != null && loaded != null) reservation.toForm(loaded) else null
            }.first { it != null }!!
            _form.value = form
            _prefilled.value = form
        }
    }

    fun saveChanges() {
        val reservation = (original.value as? Loadable.Ready)?.data ?: return
        save(reservation.userId) {
            reservations.update(it)
            _done.trySend(Unit)
        }
    }

    fun delete() {
        val reservation = (original.value as? Loadable.Ready)?.data ?: return
        // Checked against the saved start, and again here: the screen may have been open for a while.
        if (!reservation.canCancel()) {
            _messages.tryEmit("Reservations can be cancelled up to $CANCEL_HOURS hours before.")
            return
        }
        reservations.delete(id) { _messages.tryEmit("Could not delete the reservation. Try again.") }
        _done.trySend(Unit)
    }

    private fun Reservation.toForm(options: ReserveOptions): ReservationForm {
        val start = startAt?.toLocalDateTime() ?: return ReservationForm()
        val end = endAt?.toLocalDateTime() ?: start.plusHours(1)
        val club = options.clubs.find { it.id == clubId }
        return ReservationForm(
            club = club,
            start = start,
            hours = Duration.between(start, end).toHours().toInt().coerceIn(DURATIONS),
            table = club?.tables?.find { it.number == tableNumber },
            // A game that is no longer in the library keeps its name.
            game = if (gameName.isEmpty()) null else options.games.find { it.name == gameName } ?: Game(name = gameName),
        )
    }
}
