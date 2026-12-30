package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.NewsEditRoute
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
const val MAX_SUBTITLE = 50
const val MAX_DESCRIPTION = 300
private const val SAVE_TIMEOUT = 10_000L
private const val FORM = "form"

data class NewsForm(
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val photo: String? = null,
    val clubId: String? = null,
) : Serializable {
    val valid: Boolean get() = title.isNotBlank() && description.isNotBlank()
}

class NewsEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val news: NewsRepository,
    private val photos: PhotoRepository,
    clubRepository: ClubRepository,
) : ViewModel() {
    private val id: String? = savedStateHandle.toRoute<NewsEditRoute>().id
    val isNew: Boolean = id == null

    val original: StateFlow<Loadable<News?>> =
        (if (id == null) flowOf(News()) else news.news(id)).asLoadable(viewModelScope)
    val clubs: StateFlow<Loadable<List<Club>>> = clubRepository.clubs().asLoadable(viewModelScope)
    val form: StateFlow<NewsForm?> = savedStateHandle.getStateFlow(FORM, null)

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _done = Channel<Unit>(Channel.CONFLATED)
    val done: Flow<Unit> = _done.receiveAsFlow()

    init {
        if (form.value == null) {
            viewModelScope.launch {
                val item = original.filterIsInstance<Loadable.Ready<News?>>().mapNotNull { it.data }.first()
                savedStateHandle[FORM] = NewsForm(item.title, item.subtitle, item.description, item.imageUrl, item.clubId)
            }
        }
    }

    fun onTitle(value: String) = edit { copy(title = value.take(MAX_TITLE)) }
    fun onSubtitle(value: String) = edit { copy(subtitle = value.take(MAX_SUBTITLE)) }
    fun onDescription(value: String) = edit { copy(description = value.take(MAX_DESCRIPTION)) }
    fun onPhoto(value: String?) = edit { copy(photo = value) }
    fun onClub(value: String?) = edit { copy(clubId = value) }

    fun onCameraMissing() {
        _messages.tryEmit("No camera app found. Choose a photo from the gallery")
    }

    fun save(uid: String) {
        val form = form.value ?: return
        val item = (original.value as? Loadable.Ready)?.data ?: return
        if (_saving.value || !form.valid) return
        _saving.value = true
        viewModelScope.launch {
            try {
                val changed = item.copy(
                    title = form.title.trim(),
                    subtitle = form.subtitle.trim(),
                    description = form.description.trim(),
                    imageUrl = form.photo?.let { uploaded(it, uid) },
                    clubId = form.clubId,
                    createdAt = item.createdAt ?: Timestamp.now(),
                )
                withTimeoutOrNull(SAVE_TIMEOUT) { news.save(changed) }
                _done.trySend(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _messages.tryEmit("Could not save the news. Try again")
            } finally {
                _saving.value = false
            }
        }
    }

    fun delete() {
        news.delete(id ?: return) { _messages.tryEmit("Could not delete the news. Try again") }
        _done.trySend(Unit)
    }

    private suspend fun uploaded(photo: String, uid: String): String =
        if (photo.startsWith("http")) photo else photos.uploadNewsPhoto(uid, photo.toUri())

    private fun edit(change: NewsForm.() -> NewsForm) {
        form.value?.let { savedStateHandle[FORM] = it.change() }
    }
}
