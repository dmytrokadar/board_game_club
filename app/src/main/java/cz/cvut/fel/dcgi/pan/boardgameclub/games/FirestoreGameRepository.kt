package cz.cvut.fel.dcgi.pan.boardgameclub.games

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toTimestamp
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirestoreGameRepository(private val firestore: FirebaseFirestore = Firebase.firestore) : GameRepository {
    private val games = firestore.collection("games")
    private val loans = firestore.collection("loans")

    override fun games(): Flow<List<Game>> = games.orderBy("name").asFlow()

    override fun game(id: String): Flow<Game?> = games.document(id).asFlow()

    override fun myLoans(uid: String): Flow<List<Loan>> = loans.whereEqualTo("userId", uid).asFlow()

    override suspend fun borrow(gameId: String, clubId: String, uid: String) {
        val gameRef = games.document(gameId)
        val loanRef = loans.document()
        firestore.runTransaction { transaction ->
            val game = transaction.get(gameRef).toObject(Game::class.java)
            if (game == null || !game.available) throw GameUnavailableException()
            val now = LocalDateTime.now()
            transaction.update(gameRef, "available", false)
            transaction.set(
                loanRef,
                Loan(
                    userId = uid,
                    gameId = gameId,
                    gameName = game.name,
                    clubId = clubId,
                    pickupAt = now.toTimestamp(),
                    dueAt = now.plusDays(LOAN_DAYS).toTimestamp(),
                ),
            )
            null
        }.await()
    }

    override suspend fun cancelPickup(loan: Loan) {
        firestore.runTransaction { transaction ->
            transaction.update(games.document(loan.gameId), "available", true)
            transaction.delete(loans.document(loan.id))
            null
        }.await()
    }

    private companion object {
        const val LOAN_DAYS = 14L
    }
}
