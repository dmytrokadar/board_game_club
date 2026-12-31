package cz.cvut.fel.dcgi.pan.boardgameclub.push

interface PushRepository {
    suspend fun register(uid: String)
    suspend fun unregister(uid: String)
    fun saveDevice(uid: String, deviceId: String)
}
