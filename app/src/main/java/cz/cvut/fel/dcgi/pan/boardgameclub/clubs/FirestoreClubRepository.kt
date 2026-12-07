package cz.cvut.fel.dcgi.pan.boardgameclub.clubs

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow

class FirestoreClubRepository(firestore: FirebaseFirestore = Firebase.firestore) : ClubRepository {
    private val clubs = firestore.collection("clubs")

    override fun clubs(): Flow<List<Club>> = clubs.orderBy("name").asFlow()

    override fun club(id: String): Flow<Club?> = clubs.document(id).asFlow()
}
