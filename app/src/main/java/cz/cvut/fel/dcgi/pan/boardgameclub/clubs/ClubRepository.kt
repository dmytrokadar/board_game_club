package cz.cvut.fel.dcgi.pan.boardgameclub.clubs

import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

const val OPENING_HOUR = 9
const val OPENING_HOURS = "9:00-24:00"

data class Club(
    @DocumentId val id: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val tables: List<ClubTable> = emptyList(),
)

data class ClubTable(
    val number: Int = 0,
    val minPeople: Int = 0,
    val maxPeople: Int = 0,
)

interface ClubRepository {
    fun clubs(): Flow<List<Club>>
    fun club(id: String): Flow<Club?>
}
