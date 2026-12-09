package cz.cvut.fel.dcgi.pan.boardgameclub.account

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirestoreUserRepository(firestore: FirebaseFirestore = Firebase.firestore) : UserRepository {
    private val users = firestore.collection("users")

    override fun profile(uid: String): Flow<UserProfile?> = users.document(uid).asFlow()

    override suspend fun createProfile(uid: String, username: String, name: String) {
        users.document(uid).set(mapOf("username" to username, "name" to name), SetOptions.merge()).await()
    }

    override suspend fun ensureProfile(uid: String, email: String?) {
        if (!users.document(uid).get().await().exists()) {
            val name = email?.substringBefore("@").orEmpty().ifBlank { "member" }
            createProfile(uid, name, name)
        }
    }

    override fun updateProfile(uid: String, username: String, name: String, phone: String, onDenied: () -> Unit) {
        users.document(uid)
            .update(mapOf("username" to username, "name" to name, "phone" to phone))
            .addOnFailureListener { onDenied() }
    }

    override fun setFavorite(uid: String, gameId: String, favorite: Boolean, onDenied: () -> Unit) {
        val change = if (favorite) FieldValue.arrayUnion(gameId) else FieldValue.arrayRemove(gameId)
        users.document(uid).update("favoriteGameIds", change).addOnFailureListener { onDenied() }
    }

    override fun setInCart(uid: String, listingId: String, inCart: Boolean, onDenied: () -> Unit) {
        val change = if (inCart) FieldValue.arrayUnion(listingId) else FieldValue.arrayRemove(listingId)
        users.document(uid).update("cartListingIds", change).addOnFailureListener { onDenied() }
    }
}
