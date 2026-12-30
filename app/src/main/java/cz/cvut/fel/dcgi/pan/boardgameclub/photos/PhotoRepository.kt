package cz.cvut.fel.dcgi.pan.boardgameclub.photos

import android.net.Uri

interface PhotoRepository {
    suspend fun uploadListingPhoto(uid: String, photo: Uri): String
    suspend fun uploadNewsPhoto(uid: String, photo: Uri): String
}
