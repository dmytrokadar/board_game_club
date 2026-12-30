package cz.cvut.fel.dcgi.pan.boardgameclub.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val MAX_SIDE = 1600
private const val JPEG_QUALITY = 85
private const val RETRY_MILLIS = 20_000L

class FirebasePhotoRepository(
    private val context: Context,
    private val storage: FirebaseStorage = Firebase.storage,
) : PhotoRepository {

    init {
        storage.maxUploadRetryTimeMillis = RETRY_MILLIS
        storage.maxOperationRetryTimeMillis = RETRY_MILLIS
    }

    override suspend fun uploadListingPhoto(uid: String, photo: Uri): String = upload("listings/$uid", photo)

    override suspend fun uploadNewsPhoto(uid: String, photo: Uri): String = upload("news/$uid", photo)

    private suspend fun upload(folder: String, photo: Uri): String {
        val file = storage.reference.child("$folder/${UUID.randomUUID()}.jpg")
        file.putBytes(compress(photo), storageMetadata { contentType = "image/jpeg" }).await()
        return file.downloadUrl.await().toString()
    }

    private suspend fun compress(photo: Uri): ByteArray = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(context.contentResolver, photo)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val scale = MAX_SIDE.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    }
}
