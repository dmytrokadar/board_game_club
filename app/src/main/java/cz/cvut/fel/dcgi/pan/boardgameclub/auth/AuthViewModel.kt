package cz.cvut.fel.dcgi.pan.boardgameclub.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.push.PushRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class LoginState(
    val createAccount: Boolean = false,
    val busy: Boolean = false,
    val error: AuthError? = null,
    val info: String? = null,
)

private const val UNREGISTER_TIMEOUT_MS = 3000L

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(
    private val repository: AuthRepository,
    private val users: UserRepository,
    private val push: PushRepository,
) : ViewModel() {
    val authState: StateFlow<AuthState> =
        repository.authState.stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    val profile: StateFlow<UserProfile?> = authState
        .flatMapLatest { state ->
            if (state is AuthState.SignedIn) users.profile(state.uid).catch { emit(null) } else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _login = MutableStateFlow(LoginState())
    val login: StateFlow<LoginState> = _login.asStateFlow()

    init {
        viewModelScope.launch {
            authState.collect { state ->
                if (state is AuthState.SignedIn) {
                    runCatching { users.ensureProfile(state.uid, state.email) }
                    launch { runCatching { push.register(state.uid) } }
                }
            }
        }
    }

    fun switchMode() = _login.update { LoginState(createAccount = !it.createAccount) }

    fun signIn(email: String, password: String) = run { repository.signIn(email.trim(), password) }

    fun signUp(email: String, password: String, username: String, name: String) = run {
        repository.signUp(email.trim(), password, username.trim().removePrefix("@"), name.trim())
    }

    fun forgotPassword(email: String) = run {
        repository.sendPasswordReset(email.trim())
        _login.update { it.copy(info = "If this e-mail has an account, a reset link is on its way.") }
    }

    fun signOut() {
        val user = authState.value as? AuthState.SignedIn ?: return
        viewModelScope.launch {
            withTimeoutOrNull(UNREGISTER_TIMEOUT_MS) { runCatching { push.unregister(user.uid) } }
            repository.signOut()
            _login.value = LoginState()
        }
    }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            _login.update { it.copy(busy = true, error = null, info = null) }
            try {
                block()
                _login.update { it.copy(busy = false) }
            } catch (e: AuthException) {
                _login.update { it.copy(busy = false, error = e.error) }
            } catch (e: Exception) {
                _login.update { it.copy(busy = false, error = AuthError.Unknown) }
            }
        }
    }
}
