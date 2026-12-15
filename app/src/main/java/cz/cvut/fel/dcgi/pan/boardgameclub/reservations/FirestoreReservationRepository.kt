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
        val start = requireNotNull(reservation.startAt)
        val end = requireNotNull(reservation.endAt)
        // Ask the server, not the cache, so that a reservation made on another phone is seen.
        val sameTable = reservations
            .whereEqualTo("clubId", reservation.clubId)
            .whereEqualTo("tableNumber", reservation.tableNumber)
            .get(Source.SERVER)
            .await()
            .toObjects(Reservation::class.java)
        if (sameTable.any { it.overlaps(start, end) }) throw TableTakenException()
        reservations.add(reservation).await()
    }
}
