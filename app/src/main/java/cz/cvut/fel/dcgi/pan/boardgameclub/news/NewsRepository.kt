package cz.cvut.fel.dcgi.pan.boardgameclub.news

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import kotlinx.coroutines.flow.Flow

data class News(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val clubId: String? = null,
    val createdAt: Timestamp? = null,
)

data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetRoute: String = "",
    val targetId: String = "",
    val createdAt: Timestamp? = null,
    val read: Boolean = false,
)

interface NewsRepository {
    fun news(): Flow<List<News>>
    fun news(id: String): Flow<News?>
    suspend fun save(item: News)
    fun delete(id: String, onDenied: () -> Unit)

    fun notifications(uid: String): Flow<List<AppNotification>>
    fun markRead(uid: String, notificationId: String, onDenied: () -> Unit)
}
