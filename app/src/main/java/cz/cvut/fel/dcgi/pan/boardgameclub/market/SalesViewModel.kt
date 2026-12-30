package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

data class Sale(val listing: Listing, val request: PurchaseRequest?, val buyer: UserProfile?)

data class SalesUiState(val newOrders: List<Sale>, val meetups: List<Sale>, val sold: List<Sale>)

@OptIn(ExperimentalCoroutinesApi::class)
class SalesViewModel(
    private val market: MarketRepository,
    private val purchases: PurchaseRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    val state: StateFlow<Loadable<SalesUiState>> = auth.authState
        .flatMapLatest { state -> if (state is AuthState.SignedIn) sales(state.uid) else emptyFlow() }
        .asLoadable(viewModelScope)

    fun accept(request: PurchaseRequest) = save { purchases.accept(request) }
    fun decline(request: PurchaseRequest) = save { purchases.decline(request) }
    fun markSold(sale: Sale) = save { purchases.markSold(sale.listing.id) }
    fun cancel(sale: Sale) = save { purchases.cancelReservation(sale.listing.id, sale.request) }

    fun onDialerMissing() {
        _messages.tryEmit("No phone app found")
    }

    private fun save(write: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _messages.tryEmit("Could not save the change. Try again")
            } finally {
                _saving.value = false
            }
        }
    }

    private fun sales(uid: String): Flow<SalesUiState> = purchases.receivedRequests(uid).flatMapLatest { requests ->
        combine(market.myListings(uid), buyers(requests)) { listings, buyers ->
            val accepted = requests.filter { it.status == PurchaseRequest.STATUS_ACCEPTED }.associateBy { it.listingId }
            fun sales(status: String) = listings.filter { it.status == status }.map { listing ->
                val request = accepted[listing.id]
                Sale(listing, request, buyers[request?.buyerId])
            }
            SalesUiState(
                newOrders = requests.filter { it.status == PurchaseRequest.STATUS_PENDING }.mapNotNull { request ->
                    listings.find { it.id == request.listingId && it.status == Listing.STATUS_ACTIVE }
                        ?.let { Sale(it, request, buyers[request.buyerId]) }
                },
                meetups = sales(Listing.STATUS_RESERVED),
                sold = sales(Listing.STATUS_SOLD),
            )
        }
    }

    private fun buyers(requests: List<PurchaseRequest>): Flow<Map<String, UserProfile>> {
        val ids = requests.map { it.buyerId }.distinct()
        if (ids.isEmpty()) return flowOf(emptyMap())
        return combine(ids.map(users::profile)) { profiles -> profiles.filterNotNull().associateBy { it.uid } }
    }
}
