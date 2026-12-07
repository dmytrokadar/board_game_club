package cz.cvut.fel.dcgi.pan.boardgameclub.auth

import kotlinx.coroutines.flow.Flow

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val uid: String, val email: String?) : AuthState
}

enum class AuthError { WrongCredentials, EmailAlreadyUsed, WeakPassword, InvalidEmail, Offline, Unknown }

class AuthException(val error: AuthError) : Exception(error.name)

interface AuthRepository {
    val authState: Flow<AuthState>

    suspend fun signIn(email: String, password: String)
    suspend fun signUp(email: String, password: String, username: String, name: String)
    suspend fun sendPasswordReset(email: String)
    fun signOut()
}
