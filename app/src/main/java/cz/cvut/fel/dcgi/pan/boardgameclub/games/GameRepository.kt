package cz.cvut.fel.dcgi.pan.boardgameclub.games

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class Game(
    @DocumentId val id: String = "",
    val name: String = "",
    val genre: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val minPlayers: Int = 0,
    val maxPlayers: Int = 0,
    val playTimeMinutes: Int = 0,
    val clubIds: List<String> = emptyList(),
    val available: Boolean = true,
)

data class Loan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val gameName: String = "",
    val clubId: String = "",
    val pickupAt: Timestamp? = null,
    val dueAt: Timestamp? = null,
    val status: String = STATUS_RESERVED,
) {
    companion object {
        const val STATUS_RESERVED = "reserved"
        const val STATUS_BORROWED = "borrowed"
        const val STATUS_RETURNED = "returned"
    }
}

class GameUnavailableException : Exception("The game is already borrowed")

interface GameRepository {
    fun games(): Flow<List<Game>>
    fun game(id: String): Flow<Game?>
    fun myLoans(uid: String): Flow<List<Loan>>
    suspend fun borrow(gameId: String, clubId: String, uid: String)
    suspend fun cancelPickup(loan: Loan)
}
