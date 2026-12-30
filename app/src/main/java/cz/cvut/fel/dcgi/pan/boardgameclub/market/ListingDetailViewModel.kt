package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.ListingDetailRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class ListingDetailUiState(
    val listing: Listing,
    val seller: UserProfile?,
    val clubs: List<Club>,
    val ordered: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ListingDetailViewModel(
    savedStateHandle: SavedStateHandle,
    market: MarketRepository,
    clubs: ClubRepository,
    purchases: PurchaseRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val id: String = savedStateHandle.toRoute<ListingDetailRoute>().id

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val uid: Flow<String?> = auth.authState.map { (it as? AuthState.SignedIn)?.uid }.distinctUntilChanged()

    val state: StateFlow<Loadable<ListingDetailUiState?>> = combine(market.listing(id), uid, ::Pair)
        .flatMapLatest { (listing, uid) ->
            if (listing == null) {
                flowOf(null)
            } else {
                val sent = if (uid == null) flowOf(emptyList()) else purchases.sentRequests(uid)
                combine(users.profile(listing.sellerId), clubs.clubs(), sent) { seller, clubs, mine ->
                    ListingDetailUiState(
                        listing = listing,
                        seller = seller,
                        clubs = clubs.filter { it.id in listing.meetupClubIds },
                        ordered = mine.any { it.listingId == id },
                    )
                }
            }
        }
        .asLoadable(viewModelScope)

    fun setInCart(uid: String, inCart: Boolean) =
        users.setInCart(uid, id, inCart) { _messages.tryEmit("Could not update your cart. Try again") }

    fun onDialerMissing() {
        _messages.tryEmit("No phone app found")
    }
}
