package cz.cvut.fel.dcgi.pan.boardgameclub.games

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.GameDetailRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine

data class GameDetailUiState(
    val game: Game?,
    val clubs: List<Club>,
)

class GameDetailViewModel(
    savedStateHandle: SavedStateHandle,
    games: GameRepository,
    clubs: ClubRepository,
    private val users: UserRepository,
) : ViewModel() {
    private val id: String = savedStateHandle.toRoute<GameDetailRoute>().id

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<Loadable<GameDetailUiState>> =
        combine(games.game(id), clubs.clubs()) { game, all ->
            GameDetailUiState(game, all.filter { game != null && it.id in game.clubIds })
        }.asLoadable(viewModelScope)

    fun setFavorite(uid: String, favorite: Boolean) =
        users.setFavorite(uid, id, favorite) { _messages.tryEmit("Could not save your collection. Try again.") }
}
