package cz.cvut.fel.dcgi.pan.boardgameclub.auth

import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val users: UserRepository,
    private val auth: FirebaseAuth = Firebase.auth,
) : AuthRepository {

    override val authState: Flow<AuthState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            trySend(if (user == null) AuthState.SignedOut else AuthState.SignedIn(user.uid, user.email))
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signIn(email: String, password: String) {
        explainErrors { auth.signInWithEmailAndPassword(email, password).await() }
    }

    override suspend fun signUp(email: String, password: String, username: String, name: String) {
        val result = explainErrors { auth.createUserWithEmailAndPassword(email, password).await() }
        val uid = result.user?.uid ?: throw AuthException(AuthError.Unknown)
        users.createProfile(uid, username, name)
    }

    override suspend fun sendPasswordReset(email: String) {
        explainErrors { auth.sendPasswordResetEmail(email).await() }
    }

    override fun signOut() {
        auth.signOut()
    }

    private suspend fun <T> explainErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseAuthWeakPasswordException) {
        throw AuthException(AuthError.WeakPassword)
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        throw AuthException(if (e.errorCode == "ERROR_INVALID_EMAIL") AuthError.InvalidEmail else AuthError.WrongCredentials)
    } catch (e: FirebaseAuthInvalidUserException) {
        throw AuthException(AuthError.WrongCredentials)
    } catch (e: FirebaseAuthUserCollisionException) {
        throw AuthException(AuthError.EmailAlreadyUsed)
    } catch (e: FirebaseNetworkException) {
        throw AuthException(AuthError.Offline)
    } catch (e: FirebaseAuthException) {
        throw AuthException(AuthError.Unknown)
    }
}
