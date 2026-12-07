package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow

class FirestoreReservationRepository(firestore: FirebaseFirestore = Firebase.firestore) : ReservationRepository {
    private val reservations = firestore.collection("reservations")

    override fun myReservations(uid: String): Flow<List<Reservation>> = reservations.whereEqualTo("userId", uid).asFlow()

    override fun reservation(id: String): Flow<Reservation?> = reservations.document(id).asFlow()
}
