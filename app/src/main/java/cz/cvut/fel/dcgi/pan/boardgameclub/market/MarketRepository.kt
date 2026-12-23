package cz.cvut.fel.dcgi.pan.boardgameclub.market

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class Listing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerUsername: String = "",
    val sellerPhone: String = "",
    val title: String = "",
    val description: String = "",
    val genre: String = "",
    val price: Int = 0,
    val photoUrls: List<String> = emptyList(),
    val meetupClubIds: List<String> = emptyList(),
    val status: String = STATUS_ACTIVE,
    val createdAt: Timestamp? = null,
) {
    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_RESERVED = "reserved"
        const val STATUS_SOLD = "sold"
    }
}

data class PurchaseRequest(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val status: String = STATUS_PENDING,
    val createdAt: Timestamp? = null,
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_DECLINED = "declined"
    }
}

interface MarketRepository {
    fun activeListings(): Flow<List<Listing>>
    fun myListings(uid: String): Flow<List<Listing>>
    fun listing(id: String): Flow<Listing?>
    suspend fun save(listing: Listing)
    fun delete(id: String, onDenied: () -> Unit)
}
