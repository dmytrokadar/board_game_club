package cz.cvut.fel.dcgi.pan.boardgameclub.events

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow

class FirestoreEventRepository(firestore: FirebaseFirestore = Firebase.firestore) : EventRepository {
    private val events = firestore.collection("events")

    override fun events(): Flow<List<ClubEvent>> = events.orderBy("startAt").asFlow()

    override fun event(id: String): Flow<ClubEvent?> = events.document(id).asFlow()
}
