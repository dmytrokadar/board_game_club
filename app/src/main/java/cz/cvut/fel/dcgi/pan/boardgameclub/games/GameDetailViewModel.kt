package cz.cvut.fel.dcgi.pan.boardgameclub.games

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.GameDetailRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GameDetailUiState(
    val game: Game?,
    val clubs: List<Club>,
    val loan: Loan?,
    val pickupClub: Club?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class GameDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val games: GameRepository,
    clubs: ClubRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val id: String = savedStateHandle.toRoute<GameDetailRoute>().id

    private val authState: StateFlow<AuthState> =
        auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val myLoans: Flow<List<Loan>> = authState.flatMapLatest { user ->
        if (user is AuthState.SignedIn) games.myLoans(user.uid) else flowOf(emptyList())
    }

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<Loadable<GameDetailUiState>> =
        combine(games.game(id), clubs.clubs(), myLoans) { game, all, loans ->
            val loan = loans
                .filter { game != null && !game.available && it.gameId == game.id && it.status != Loan.STATUS_RETURNED }
                .maxByOrNull { it.dueAt?.seconds ?: 0 }
            GameDetailUiState(
                game = game,
                clubs = all.filter { game != null && it.id in game.clubIds },
                loan = loan,
                pickupClub = all.find { it.id == loan?.clubId },
            )
        }.asLoadable(viewModelScope)

    fun setFavorite(uid: String, favorite: Boolean) =
        users.setFavorite(uid, id, favorite) { _messages.tryEmit("Could not save your collection. Try again.") }

    fun borrow(clubId: String) {
        val user = authState.value as? AuthState.SignedIn ?: return
        save("Reserved. You can pick the game up at the club.") { games.borrow(id, clubId, user.uid) }
    }

    fun cancelPickup(loan: Loan) = save("Pickup cancelled.") { games.cancelPickup(loan) }

    private fun save(success: String, write: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            val message = try {
                write()
                success
            } catch (e: CancellationException) {
                throw e
            } catch (e: GameUnavailableException) {
                "Somebody was faster. This game is already borrowed."
            } catch (e: Exception) {
                "Could not save it. Check your connection and try again."
            } finally {
                _saving.value = false
            }
            _messages.emit(message)
        }
    }
}
