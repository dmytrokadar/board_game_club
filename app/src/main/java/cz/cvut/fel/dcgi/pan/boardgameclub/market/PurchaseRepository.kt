package cz.cvut.fel.dcgi.pan.boardgameclub.market

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class PurchaseRequest(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val buyerId: String = "",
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

interface PurchaseRepository {
    fun sentRequests(buyerId: String): Flow<List<PurchaseRequest>>
    fun receivedRequests(sellerId: String): Flow<List<PurchaseRequest>>
    suspend fun send(buyerId: String, listings: List<Listing>)
    fun withdraw(requestId: String, onDenied: () -> Unit)
    suspend fun accept(request: PurchaseRequest)
    suspend fun decline(request: PurchaseRequest)
    suspend fun markSold(listingId: String)
    suspend fun cancelReservation(listingId: String, request: PurchaseRequest?)
}
