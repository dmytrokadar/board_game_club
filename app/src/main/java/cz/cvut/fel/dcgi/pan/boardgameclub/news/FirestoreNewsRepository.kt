package cz.cvut.fel.dcgi.pan.boardgameclub.news

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.data.asFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirestoreNewsRepository(private val firestore: FirebaseFirestore = Firebase.firestore) : NewsRepository {
    private val news = firestore.collection("news")

    override fun news(): Flow<List<News>> = news.orderBy("createdAt", Query.Direction.DESCENDING).asFlow()

    override fun news(id: String): Flow<News?> = news.document(id).asFlow()

    override suspend fun save(item: News) {
        val document = if (item.id.isEmpty()) news.document() else news.document(item.id)
        document.set(item).await()
    }

    override fun delete(id: String, onDenied: () -> Unit) {
        news.document(id).delete().addOnFailureListener { onDenied() }
    }

    override fun notifications(uid: String): Flow<List<AppNotification>> = firestore
        .collection("users").document(uid).collection("notifications")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(50)
        .asFlow()

    override fun markRead(uid: String, notificationId: String, onDenied: () -> Unit) {
        firestore.collection("users").document(uid).collection("notifications").document(notificationId)
            .update("read", true)
            .addOnFailureListener { onDenied() }
    }
}
