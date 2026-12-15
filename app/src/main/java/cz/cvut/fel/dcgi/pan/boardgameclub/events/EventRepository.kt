package cz.cvut.fel.dcgi.pan.boardgameclub.events

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import kotlinx.coroutines.flow.Flow

data class ClubEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val imageUrl: String? = null,
    val clubId: String = "",
    val startAt: Timestamp? = null,
    val endAt: Timestamp? = null,
    val gameIds: List<String> = emptyList(),
    val participantIds: List<String> = emptyList(),
    /** 0 means no limit. */
    val maxParticipants: Int = 0,
) {
    @get:Exclude
    val full: Boolean get() = maxParticipants > 0 && participantIds.size >= maxParticipants
}

class EventFullException : Exception("The event is full")

interface EventRepository {
    fun events(): Flow<List<ClubEvent>>
    fun event(id: String): Flow<ClubEvent?>

    /** Adds the user to the participants, or throws [EventFullException] when there is no place left. */
    suspend fun join(id: String, uid: String)
    fun leave(id: String, uid: String, onDenied: () -> Unit)
}
