package cz.cvut.fel.dcgi.pan.boardgameclub.market

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class Listing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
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

interface MarketRepository {
    fun activeListings(): Flow<List<Listing>>
    fun myListings(uid: String): Flow<List<Listing>>
    fun listing(id: String): Flow<Listing?>
    suspend fun save(listing: Listing)
    fun delete(id: String, onDenied: () -> Unit)
}
