package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    private val news: NewsRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val authState: StateFlow<AuthState> = auth.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val notifications: StateFlow<Loadable<List<AppNotification>>> = authState
        .flatMapLatest { state -> if (state is AuthState.SignedIn) news.notifications(state.uid) else emptyFlow() }
        .asLoadable(viewModelScope)

    fun open(notification: AppNotification) {
        val user = authState.value as? AuthState.SignedIn ?: return
        if (!notification.read) {
            news.markRead(user.uid, notification.id) { _messages.tryEmit("Could not update the notification") }
        }
    }
}
