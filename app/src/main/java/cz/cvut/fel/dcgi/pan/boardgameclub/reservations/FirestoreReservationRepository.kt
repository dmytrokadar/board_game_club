package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirestoreReservationRepository(firestore: FirebaseFirestore = Firebase.firestore) : ReservationRepository {
    private val reservations = firestore.collection("reservations")

    override fun myReservations(uid: String): Flow<List<Reservation>> = reservations.whereEqualTo("userId", uid).asFlow()

    override fun reservation(id: String): Flow<Reservation?> = reservations.document(id).asFlow()

    override fun clubReservations(clubId: String): Flow<List<Reservation>> =
        reservations.whereEqualTo("clubId", clubId).asFlow()

    override suspend fun reserve(reservation: Reservation) {
        requireBelowLimit(reservation.userId)
        requireFreeTable(reservation)
        reservations.add(reservation).await()
    }

    override suspend fun update(reservation: Reservation) {
        requireFreeTable(reservation)
        reservations.document(reservation.id).set(reservation).await()
    }

    override fun delete(id: String, onDenied: () -> Unit) {
        reservations.document(id).delete().addOnFailureListener { onDenied() }
    }

    private suspend fun requireBelowLimit(uid: String) {
        val mine = reservations
            .whereEqualTo("userId", uid)
            .get(Source.SERVER)
            .await()
            .toObjects(Reservation::class.java)
        if (mine.count { it.isUpcoming() } >= MAX_RESERVATIONS) throw ReservationLimitException()
    }

    private suspend fun requireFreeTable(reservation: Reservation) {
        val start = requireNotNull(reservation.startAt)
        val end = requireNotNull(reservation.endAt)
        val sameTable = reservations
            .whereEqualTo("clubId", reservation.clubId)
            .whereEqualTo("tableNumber", reservation.tableNumber)
            .get(Source.SERVER)
            .await()
            .toObjects(Reservation::class.java)
        if (sameTable.any { it.id != reservation.id && it.overlaps(start, end) }) throw TableTakenException()
    }
}
