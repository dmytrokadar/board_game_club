package cz.cvut.fel.dcgi.pan.boardgameclub.push

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.android.ext.android.inject

class ClubMessagingService : FirebaseMessagingService() {
    private val push: PushRepository by inject()

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        Notifications.show(
            this,
            PushMessage(
                type = data["type"] ?: return,
                title = data["title"] ?: return,
                body = data["body"].orEmpty(),
                targetRoute = data["targetRoute"].orEmpty(),
                targetId = data["targetId"].orEmpty(),
            ),
        )
    }

    override fun onRegistered(installationId: String) {
        Firebase.auth.currentUser?.let { push.saveDevice(it.uid, installationId) }
    }
}
