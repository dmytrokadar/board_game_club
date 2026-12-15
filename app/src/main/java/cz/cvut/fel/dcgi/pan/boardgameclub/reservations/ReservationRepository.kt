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

class TableTakenException : Exception("The table is already reserved")

/** Two reservations clash when their times overlap; one may start exactly when the other ends. */
fun Reservation.overlaps(start: Timestamp, end: Timestamp): Boolean {
    val from = startAt ?: return false
    val to = endAt ?: return false
    return from < end && start < to
}

interface ReservationRepository {
    fun myReservations(uid: String): Flow<List<Reservation>>
    fun reservation(id: String): Flow<Reservation?>
    fun clubReservations(clubId: String): Flow<List<Reservation>>

    /** Saves a new reservation, or throws [TableTakenException] when the table is taken at that time. */
    suspend fun reserve(reservation: Reservation)

    /** Saves the changes of an existing reservation, or throws [TableTakenException] like [reserve]. */
    suspend fun update(reservation: Reservation)

    fun delete(id: String, onDenied: () -> Unit)
}
