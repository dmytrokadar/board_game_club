package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class Reservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val tableNumber: Int = 0,
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    val gameName: String = "",
)

interface ReservationRepository {
    fun myReservations(uid: String): Flow<List<Reservation>>
    fun reservation(id: String): Flow<Reservation?>
}
