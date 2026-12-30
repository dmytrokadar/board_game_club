package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.Listing
import cz.cvut.fel.dcgi.pan.boardgameclub.market.MarketRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.PurchaseRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.PurchaseRequest
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.Reservation
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ReservationRepository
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class ProductItem(val listing: Listing, val newOrders: Int)

data class ReservationItem(val reservation: Reservation, val address: String)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    newsRepository: NewsRepository,
    games: GameRepository,
    reservationRepository: ReservationRepository,
    clubs: ClubRepository,
    market: MarketRepository,
    purchases: PurchaseRepository,
    private val users: UserRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val uid: Flow<String?> = auth.authState.map { (it as? AuthState.SignedIn)?.uid }.distinctUntilChanged()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val news: StateFlow<Loadable<List<News>>> = newsRepository.news().asLoadable(viewModelScope)

    val reservations: StateFlow<Loadable<List<ReservationItem>>> = forUser { id ->
        combine(reservationRepository.myReservations(id), clubs.clubs()) { list, allClubs ->
            val now = Timestamp.now()
            list.filter { (it.endAt ?: it.startAt)?.let { end -> end >= now } == true }
                .sortedBy { it.startAt }
                .map { r -> ReservationItem(r, allClubs.firstOrNull { it.id == r.clubId }?.address.orEmpty()) }
        }
    }

    val collection: StateFlow<Loadable<List<Game>>> = forUser { id ->
        combine(games.games(), users.profile(id)) { all, profile ->
            val favourites = profile?.favoriteGameIds.orEmpty().toSet()
            all.filter { it.id in favourites }
        }
    }

    val products: StateFlow<Loadable<List<ProductItem>>> = forUser { id ->
        combine(market.myListings(id), purchases.receivedRequests(id)) { list, requests ->
            val pending = requests.filter { it.status == PurchaseRequest.STATUS_PENDING }
            list.sortedByDescending { it.createdAt }
                .map { listing ->
                    val active = listing.status == Listing.STATUS_ACTIVE
                    ProductItem(listing, if (active) pending.count { it.listingId == listing.id } else 0)
                }
        }
    }

    fun setFavorite(uid: String, gameId: String, favorite: Boolean) =
        users.setFavorite(uid, gameId, favorite) { _messages.tryEmit("Could not save your collection. Try again") }

    private fun <T> forUser(source: (String) -> Flow<T>): StateFlow<Loadable<T>> =
        uid.flatMapLatest { id -> if (id == null) emptyFlow() else source(id) }.asLoadable(viewModelScope)
}
