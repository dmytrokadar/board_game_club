package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class CartItem(val id: String, val listing: Listing?)

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModel(
    private val market: MarketRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val authState: StateFlow<AuthState> = auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val items: StateFlow<Loadable<List<CartItem>>> = authState
        .flatMapLatest { state -> if (state is AuthState.SignedIn) users.profile(state.uid) else emptyFlow() }
        .map { it?.cartListingIds.orEmpty().asReversed() }
        .distinctUntilChanged()
        .flatMapLatest(::cartItems)
        .asLoadable(viewModelScope)

    fun remove(id: String) {
        val user = authState.value as? AuthState.SignedIn ?: return
        users.setInCart(user.uid, id, false) { _messages.tryEmit("Could not update your cart. Try again") }
    }

    private fun cartItems(ids: List<String>): Flow<List<CartItem>> =
        if (ids.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(ids.map { id -> market.listing(id).map { CartItem(id, it) } }) { it.toList() }
        }
}
