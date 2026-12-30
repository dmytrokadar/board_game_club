package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.games.ALL_GENRES
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class MarketViewModel(
    repository: MarketRepository,
    purchases: PurchaseRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _genre = MutableStateFlow(ALL_GENRES)
    val genre: StateFlow<String> = _genre.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val listings: StateFlow<Loadable<List<Listing>>> =
        combine(repository.activeListings().asLoadable(viewModelScope), _query, _genre) { all, q, g ->
            if (all is Loadable.Ready) Loadable.Ready(all.data.filter { it.matches(q, g) }) else all
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Loadable.Loading)

    val ordered: StateFlow<Set<String>> = auth.authState
        .flatMapLatest { state -> if (state is AuthState.SignedIn) purchases.sentRequests(state.uid) else flowOf(emptyList()) }
        .map { requests -> requests.map { it.listingId }.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun onQuery(value: String) {
        _query.value = value
    }

    fun onGenre(value: String) {
        _genre.value = value
    }

    fun setInCart(uid: String, listingId: String, inCart: Boolean) =
        users.setInCart(uid, listingId, inCart) { _messages.tryEmit("Could not update your cart. Try again") }

    private fun Listing.matches(query: String, genre: String): Boolean {
        val q = query.trim()
        val textOk = q.isEmpty() || title.contains(q, ignoreCase = true) || this.genre.contains(q, ignoreCase = true)
        return textOk && (genre == ALL_GENRES || this.genre == genre)
    }
}
