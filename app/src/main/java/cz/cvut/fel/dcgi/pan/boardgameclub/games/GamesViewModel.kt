package cz.cvut.fel.dcgi.pan.boardgameclub.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

const val ALL_GENRES = "All games"
val GENRES = listOf(ALL_GENRES, "Strategy", "Family", "Party", "18+", "Other")

class GamesViewModel(
    repository: GameRepository,
    private val users: UserRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _genre = MutableStateFlow(ALL_GENRES)
    val genre: StateFlow<String> = _genre.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val games: StateFlow<Loadable<List<Game>>> = combine(repository.games().asLoadable(viewModelScope), _query, _genre) { all, q, g ->
        if (all is Loadable.Ready) Loadable.Ready(all.data.filter { it.matches(q, g) }) else all
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Loadable.Loading)

    fun onQuery(value: String) {
        _query.value = value
    }

    fun onGenre(value: String) {
        _genre.value = value
    }

    fun setFavorite(uid: String, gameId: String, favorite: Boolean) =
        users.setFavorite(uid, gameId, favorite) { _messages.tryEmit("Could not save your collection. Try again.") }

    private fun Game.matches(query: String, genre: String): Boolean {
        val q = query.trim()
        val textOk = q.isEmpty() || name.contains(q, ignoreCase = true) || this.genre.contains(q, ignoreCase = true)
        return textOk && (genre == ALL_GENRES || this.genre == genre)
    }
}
