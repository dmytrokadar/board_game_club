package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartItem(val id: String, val listing: Listing?, val selected: Boolean) {
    val available: Boolean get() = listing?.status == Listing.STATUS_ACTIVE
}

data class Order(val request: PurchaseRequest, val listing: Listing?)

data class CartUiState(val items: List<CartItem>, val orders: List<Order>) {
    val chosen: List<Listing> get() = items.filter { it.selected && it.available }.mapNotNull { it.listing }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModel(
    private val market: MarketRepository,
    private val purchases: PurchaseRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val authState: StateFlow<AuthState> = auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)
    private val unselected = MutableStateFlow(emptySet<String>())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    val state: StateFlow<Loadable<CartUiState>> = authState
        .flatMapLatest { state -> if (state is AuthState.SignedIn) cart(state.uid) else emptyFlow() }
        .asLoadable(viewModelScope)

    fun select(id: String, selected: Boolean) {
        unselected.update { if (selected) it - id else it + id }
    }

    fun remove(listingId: String) {
        val user = authState.value as? AuthState.SignedIn ?: return
        users.setInCart(user.uid, listingId, false) { _messages.tryEmit("Could not update your cart. Try again") }
    }

    fun removeOrder(order: Order) {
        purchases.withdraw(order.request.id) { _messages.tryEmit("Could not remove the order. Try again") }
        remove(order.request.listingId)
    }

    fun checkout() {
        val user = authState.value as? AuthState.SignedIn ?: return
        val listings = (state.value as? Loadable.Ready)?.data?.chosen.orEmpty()
        if (_sending.value || listings.isEmpty()) return
        _sending.value = true
        viewModelScope.launch {
            try {
                purchases.send(user.uid, listings)
                _messages.tryEmit("Order sent. Wait for the seller to confirm it")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _messages.tryEmit("Could not send the order. Try again")
            } finally {
                _sending.value = false
            }
        }
    }

    private fun cart(uid: String): Flow<CartUiState> {
        val requests = purchases.sentRequests(uid)
        val orders = requests.flatMapLatest { sent ->
            listings(sent.map { it.listingId }).map { listings -> sent.zip(listings, ::Order) }
        }
        val items = users.profile(uid)
            .map { it?.cartListingIds.orEmpty().asReversed() }
            .distinctUntilChanged()
            .flatMapLatest { ids -> listings(ids).map { ids.zip(it) } }
        return combine(items, orders, unselected) { cart, sent, skipped ->
            val ordered = sent.map { it.request.listingId }
            CartUiState(
                items = cart.filter { (id) -> id !in ordered }.map { (id, listing) -> CartItem(id, listing, id !in skipped) },
                orders = sent,
            )
        }
    }

    private fun listings(ids: List<String>): Flow<List<Listing?>> =
        if (ids.isEmpty()) flowOf(emptyList()) else combine(ids.map(market::listing)) { it.toList() }
}
