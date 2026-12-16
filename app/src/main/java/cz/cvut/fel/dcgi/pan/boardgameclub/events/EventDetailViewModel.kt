package cz.cvut.fel.dcgi.pan.boardgameclub.events

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.EventDetailRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventDetailUiState(
    val event: ClubEvent?,
    val club: Club?,
    val games: List<Game>,
    val joined: Boolean,
)

class EventDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val events: EventRepository,
    clubs: ClubRepository,
    games: GameRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val id: String = savedStateHandle.toRoute<EventDetailRoute>().id

    private val authState: StateFlow<AuthState> =
        auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val _joining = MutableStateFlow(false)
    val joining: StateFlow<Boolean> = _joining.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<Loadable<EventDetailUiState>> =
        combine(events.event(id), clubs.clubs(), games.games(), authState) { event, clubs, games, user ->
            EventDetailUiState(
                event = event,
                club = clubs.find { it.id == event?.clubId },
                games = games.filter { event != null && it.id in event.gameIds },
                joined = user is AuthState.SignedIn && event != null && user.uid in event.participantIds,
            )
        }.asLoadable(viewModelScope)

    fun join() {
        val user = authState.value as? AuthState.SignedIn ?: return
        if (_joining.value) return
        viewModelScope.launch {
            _joining.value = true
            val message = try {
                events.join(id, user.uid)
                "You are going. See you there!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: EventFullException) {
                "Somebody took the last place. This event is full."
            } catch (e: Exception) {
                "Could not join the event. Check your connection and try again."
            } finally {
                _joining.value = false
            }
            _messages.emit(message)
        }
    }

    fun leave() {
        val user = authState.value as? AuthState.SignedIn ?: return
        events.leave(id, user.uid) { _messages.tryEmit("Could not leave the event. Try again.") }
    }
}
