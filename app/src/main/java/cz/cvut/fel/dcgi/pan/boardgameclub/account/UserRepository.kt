package cz.cvut.fel.dcgi.pan.boardgameclub.account

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import kotlinx.coroutines.flow.Flow

data class UserProfile(
    @DocumentId val uid: String = "",
    val username: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val phone: String = "",
    val role: String = ROLE_MEMBER,
    val favoriteGameIds: List<String> = emptyList(),
    val cartListingIds: List<String> = emptyList(),
) {
    @get:Exclude
    val admin: Boolean get() = role == ROLE_ADMIN

    companion object {
        const val ROLE_MEMBER = "member"
        const val ROLE_ADMIN = "admin"
    }
}

interface UserRepository {
    fun profile(uid: String): Flow<UserProfile?>

    suspend fun createProfile(uid: String, username: String, name: String)
    suspend fun ensureProfile(uid: String, email: String?)
    fun updateProfile(uid: String, username: String, name: String, phone: String, onDenied: () -> Unit)

    fun setFavorite(uid: String, gameId: String, favorite: Boolean, onDenied: () -> Unit)
    fun setInCart(uid: String, listingId: String, inCart: Boolean, onDenied: () -> Unit)
}
