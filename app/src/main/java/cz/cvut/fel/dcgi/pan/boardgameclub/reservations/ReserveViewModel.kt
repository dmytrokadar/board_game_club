package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val DAY_AND_TIME = DateTimeFormatter.ofPattern("EEE, MMM d, HH:mm", Locale.ENGLISH)

@OptIn(ExperimentalCoroutinesApi::class)
class ReserveViewModel(
    reservations: ReservationRepository,
    clubs: ClubRepository,
    games: GameRepository,
    auth: AuthRepository,
) : ReservationFormViewModel(reservations, clubs, games) {
    private val authState: StateFlow<AuthState> =
        auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    /** The user's reservations that are not over yet, the nearest first. */
    val myReservations: StateFlow<List<Reservation>> = authState
        .flatMapLatest { state ->
            if (state is AuthState.SignedIn) reservations.myReservations(state.uid) else flowOf(emptyList())
        }
        .map { all ->
            val now = Timestamp.now()
            all.filter { (it.endAt ?: now) > now }.sortedBy { it.startAt }
        }
        .catch {
            emit(emptyList())
            _messages.emit("Could not load your reservations.")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun confirm() {
        val user = authState.value as? AuthState.SignedIn ?: return
        val start = form.value.start
        save(user.uid) { reservation ->
            reservations.reserve(reservation)
            _form.value = ReservationForm()
            _messages.tryEmit("Table ${reservation.tableNumber} is reserved for ${start.format(DAY_AND_TIME)}.")
        }
    }
}
