package cz.cvut.fel.dcgi.pan.boardgameclub.clubs

import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class Club(
    @DocumentId val id: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val openingHours: String = "",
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
