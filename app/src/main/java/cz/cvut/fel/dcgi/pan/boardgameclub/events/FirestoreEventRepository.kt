package cz.cvut.fel.dcgi.pan.boardgameclub.events

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirestoreEventRepository(private val firestore: FirebaseFirestore = Firebase.firestore) : EventRepository {
    private val events = firestore.collection("events")

    override fun events(): Flow<List<ClubEvent>> = events.orderBy("startAt").asFlow()

    override fun event(id: String): Flow<ClubEvent?> = events.document(id).asFlow()

    // A transaction, so that two people cannot both take the last place.
    override suspend fun join(id: String, uid: String) {
        firestore.runTransaction { transaction ->
            val event = transaction.get(events.document(id)).toObject(ClubEvent::class.java)
            if (event != null && uid !in event.participantIds && event.full) throw EventFullException()
            transaction.update(events.document(id), "participantIds", FieldValue.arrayUnion(uid))
            null
        }.await()
    }

    override fun leave(id: String, uid: String, onDenied: () -> Unit) {
        events.document(id).update("participantIds", FieldValue.arrayRemove(uid)).addOnFailureListener { onDenied() }
    }
}
