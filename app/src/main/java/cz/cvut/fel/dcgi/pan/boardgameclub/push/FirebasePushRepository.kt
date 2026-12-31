package cz.cvut.fel.dcgi.pan.boardgameclub.push

import android.os.Build
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.installations.installations
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.tasks.await

class FirebasePushRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore,
    private val messaging: FirebaseMessaging = Firebase.messaging,
    private val installations: FirebaseInstallations = Firebase.installations,
) : PushRepository {
    override suspend fun register(uid: String) {
        messaging.register().await()
        saveDevice(uid, installations.id.await())
    }

    override suspend fun unregister(uid: String) {
        device(uid, installations.id.await()).delete().await()
        messaging.unregister().await()
    }

    override fun saveDevice(uid: String, deviceId: String) {
        device(uid, deviceId).set(mapOf("model" to Build.MODEL, "updatedAt" to FieldValue.serverTimestamp()))
    }

    private fun device(uid: String, deviceId: String) =
        firestore.collection("users").document(uid).collection("devices").document(deviceId)
}
