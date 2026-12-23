package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.ListingEditRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.photos.PhotoRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import java.io.Serializable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

const val MAX_TITLE = 50
const val MAX_DESCRIPTION = 300
private const val MAX_PRICE_DIGITS = 6
private const val SAVE_TIMEOUT = 10_000L
private const val FORM = "form"

data class ListingForm(
    val title: String = "",
    val description: String = "",
    val price: String = "",
    val genre: String = "",
    val photo: String? = null,
    val clubIds: List<String> = emptyList(),
) : Serializable {
    val priceValid: Boolean get() = (price.toIntOrNull() ?: 0) > 0
    val valid: Boolean get() = title.isNotBlank() && priceValid && genre.isNotEmpty() && clubIds.isNotEmpty()
}

class ListingEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val market: MarketRepository,
    private val photos: PhotoRepository,
    clubRepository: ClubRepository,
) : ViewModel() {
    private val id: String? = savedStateHandle.toRoute<ListingEditRoute>().id
    val isNew: Boolean = id == null

    val original: StateFlow<Loadable<Listing?>> =
        (if (id == null) flowOf(Listing()) else market.listing(id)).asLoadable(viewModelScope)
    val clubs: StateFlow<Loadable<List<Club>>> = clubRepository.clubs().asLoadable(viewModelScope)
    val form: StateFlow<ListingForm?> = savedStateHandle.getStateFlow(FORM, null)

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _done = Channel<Unit>(Channel.CONFLATED)
    val done: Flow<Unit> = _done.receiveAsFlow()

    init {
        if (form.value == null) {
            viewModelScope.launch {
                val listing = original.filterIsInstance<Loadable.Ready<Listing?>>().mapNotNull { it.data }.first()
                savedStateHandle[FORM] = listing.toForm()
            }
        }
    }

    fun onTitle(value: String) = edit { copy(title = value.take(MAX_TITLE)) }
    fun onDescription(value: String) = edit { copy(description = value.take(MAX_DESCRIPTION)) }
    fun onPrice(value: String) = edit { copy(price = value.filter { it in '0'..'9' }.take(MAX_PRICE_DIGITS)) }
    fun onGenre(value: String) = edit { copy(genre = value) }
    fun onPhoto(value: String?) = edit { copy(photo = value) }
    fun addClub(clubId: String) = edit { copy(clubIds = (clubIds + clubId).distinct()) }
    fun removeClub(clubId: String) = edit { copy(clubIds = clubIds - clubId) }

    fun onCameraMissing() {
        _messages.tryEmit("No camera app found. Choose a photo from the gallery")
    }

    fun save(seller: UserProfile) {
        val form = form.value ?: return
        val listing = (original.value as? Loadable.Ready)?.data ?: return
        if (_saving.value || !form.valid) return
        _saving.value = true
        viewModelScope.launch {
            try {
                val photo = form.photo?.let { uploaded(it, seller.uid) }
                val changed = listing.copy(
                    sellerId = seller.uid,
                    sellerName = seller.name,
                    sellerUsername = seller.username,
                    sellerPhone = seller.phone,
                    title = form.title.trim(),
                    description = form.description.trim(),
                    genre = form.genre,
                    price = form.price.toInt(),
                    photoUrls = listOfNotNull(photo),
                    meetupClubIds = form.clubIds,
                    createdAt = listing.createdAt ?: Timestamp.now(),
                )
                withTimeoutOrNull(SAVE_TIMEOUT) { market.save(changed) }
                _done.trySend(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _messages.tryEmit("Could not save the product. Try again")
            } finally {
                _saving.value = false
            }
        }
    }

    fun delete() {
        market.delete(id ?: return) { _messages.tryEmit("Could not delete the product. Try again") }
        _done.trySend(Unit)
    }

    private suspend fun uploaded(photo: String, uid: String): String =
        if (photo.startsWith("http")) photo else photos.uploadListingPhoto(uid, photo.toUri())

    private fun edit(change: ListingForm.() -> ListingForm) {
        form.value?.let { savedStateHandle[FORM] = it.change() }
    }

    private fun Listing.toForm() = ListingForm(
        title = title,
        description = description,
        price = if (price > 0) price.toString() else "",
        genre = genre,
        photo = photoUrls.firstOrNull(),
        clubIds = meetupClubIds,
    )
}
