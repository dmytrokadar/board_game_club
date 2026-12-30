package cz.cvut.fel.dcgi.pan.boardgameclub.market

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestorePurchaseRepository(private val firestore: FirebaseFirestore = Firebase.firestore) : PurchaseRepository {
    private val requests = firestore.collection("purchaseRequests")
    private val listings = firestore.collection("listings")
    private val users = firestore.collection("users")

    override fun sentRequests(buyerId: String): Flow<List<PurchaseRequest>> = requests
        .whereEqualTo("buyerId", buyerId)
        .asFlow<PurchaseRequest>()
        .map { list -> list.sortedByDescending { it.createdAt } }

    override fun receivedRequests(sellerId: String): Flow<List<PurchaseRequest>> = requests
        .whereEqualTo("sellerId", sellerId)
        .asFlow<PurchaseRequest>()
        .map { list -> list.sortedBy { it.createdAt } }

    override suspend fun send(buyerId: String, listings: List<Listing>) = transaction {
        listings.forEach { listing ->
            set(
                requests.document("${listing.id}_$buyerId"),
                PurchaseRequest(
                    listingId = listing.id,
                    buyerId = buyerId,
                    sellerId = listing.sellerId,
                    createdAt = Timestamp.now(),
                ),
            )
        }
        update(users.document(buyerId), "cartListingIds", FieldValue.arrayRemove(*listings.map { it.id }.toTypedArray()))
    }

    override fun withdraw(requestId: String, onDenied: () -> Unit) {
        requests.document(requestId).delete().addOnFailureListener { onDenied() }
    }

    override suspend fun accept(request: PurchaseRequest) = transaction {
        setRequestStatus(request, PurchaseRequest.STATUS_ACCEPTED)
        setListingStatus(request.listingId, Listing.STATUS_RESERVED)
    }

    override suspend fun decline(request: PurchaseRequest) = transaction {
        setRequestStatus(request, PurchaseRequest.STATUS_DECLINED)
    }

    override suspend fun markSold(listingId: String) = transaction {
        setListingStatus(listingId, Listing.STATUS_SOLD)
    }

    override suspend fun cancelReservation(listingId: String, request: PurchaseRequest?) = transaction {
        if (request != null) setRequestStatus(request, PurchaseRequest.STATUS_DECLINED)
        setListingStatus(listingId, Listing.STATUS_ACTIVE)
    }

    private fun Transaction.setRequestStatus(request: PurchaseRequest, status: String) {
        update(requests.document(request.id), "status", status)
    }

    private fun Transaction.setListingStatus(listingId: String, status: String) {
        update(listings.document(listingId), "status", status)
    }

    private suspend fun transaction(write: Transaction.() -> Unit) {
        firestore.runTransaction { transaction ->
            transaction.write()
            null
        }.await()
    }
}
