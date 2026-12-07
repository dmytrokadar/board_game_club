package cz.cvut.fel.dcgi.pan.boardgameclub.events

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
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
    val maxParticipants: Int = 0,
)

interface EventRepository {
    fun events(): Flow<List<ClubEvent>>
    fun event(id: String): Flow<ClubEvent?>
}
