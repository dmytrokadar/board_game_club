package cz.cvut.fel.dcgi.pan.boardgameclub.games

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow

class FirestoreGameRepository(firestore: FirebaseFirestore = Firebase.firestore) : GameRepository {
    private val games = firestore.collection("games")
    private val loans = firestore.collection("loans")

    override fun games(): Flow<List<Game>> = games.orderBy("name").asFlow()

    override fun game(id: String): Flow<Game?> = games.document(id).asFlow()

    override fun myLoans(uid: String): Flow<List<Loan>> = loans.whereEqualTo("userId", uid).asFlow()
}
