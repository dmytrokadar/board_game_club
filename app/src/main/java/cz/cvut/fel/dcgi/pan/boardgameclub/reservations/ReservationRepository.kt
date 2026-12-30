package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

const val MAX_RESERVATIONS = 3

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

class ReservationLimitException : Exception("The user has too many reservations")

fun Reservation.isUpcoming(): Boolean {
    val now = Timestamp.now()
    return (endAt ?: now) > now
}

fun Reservation.overlaps(start: Timestamp, end: Timestamp): Boolean {
    val from = startAt ?: return false
    val to = endAt ?: return false
    return from < end && start < to
}

interface ReservationRepository {
    fun myReservations(uid: String): Flow<List<Reservation>>
    fun reservation(id: String): Flow<Reservation?>
    fun clubReservations(clubId: String): Flow<List<Reservation>>

    suspend fun reserve(reservation: Reservation)

    suspend fun update(reservation: Reservation)

    fun delete(id: String, onDenied: () -> Unit)
}
