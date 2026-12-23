package cz.cvut.fel.dcgi.pan.boardgameclub.market

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreMarketRepository(firestore: FirebaseFirestore = Firebase.firestore) : MarketRepository {
    private val listings = firestore.collection("listings")

    override fun activeListings(): Flow<List<Listing>> = listings
        .whereEqualTo("status", Listing.STATUS_ACTIVE)
        .asFlow<Listing>()
        .map { list -> list.sortedByDescending { it.createdAt } }

    override fun myListings(uid: String): Flow<List<Listing>> = listings.whereEqualTo("sellerId", uid).asFlow()

    override fun listing(id: String): Flow<Listing?> = listings.document(id).asFlow()

    override suspend fun save(listing: Listing) {
        val document = if (listing.id.isEmpty()) listings.document() else listings.document(listing.id)
        document.set(listing).await()
    }

    override fun delete(id: String, onDenied: () -> Unit) {
        listings.document(id).delete().addOnFailureListener { onDenied() }
    }
}
