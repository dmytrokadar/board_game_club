package cz.cvut.fel.dcgi.pan.boardgameclub.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import java.io.File

private val Green = Color(0xFF166534)

@Composable
fun FormField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    valid: Boolean = false,
) {
    TextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = { Text(hint) },
        trailingIcon = if (valid) ({ Icon(Icons.Outlined.Check, null, tint = Green) }) else null,
        singleLine = singleLine,
        keyboardOptions = keyboard,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
fun PictureField(photo: String?, onPhoto: (String?) -> Unit, onCameraMissing: () -> Unit) {
    val context = LocalContext.current
    var cameraPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken -> if (taken) cameraPhoto?.let(onPhoto) }
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let { onPhoto(it.toString()) } }

    ClubCard(Modifier.fillMaxWidth()) {
        Column {
            if (photo != null) {
                AsyncImage(
                    photo,
                    "Picture",
                    Modifier.fillMaxWidth().height(200.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Picture", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (photo != null) {
                    IconButton({ onPhoto(null) }) {
                        Icon(Icons.Outlined.Delete, "Remove picture", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton({
                    val uri = newPhotoUri(context)
                    cameraPhoto = uri.toString()
                    try {
                        camera.launch(uri)
                    } catch (_: ActivityNotFoundException) {
                        onCameraMissing()
                    }
                }) { Icon(Icons.Outlined.PhotoCamera, "Take a photo", tint = Green) }
                IconButton({ gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Outlined.FileUpload, "Choose from gallery", tint = Green)
                }
            }
        }
    }
}

private fun newPhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File.createTempFile("photo", ".jpg", folder)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
fun FormButtons(
    item: String,
    deleteWarning: String,
    isNew: Boolean,
    saving: Boolean,
    canSave: Boolean,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onSave, Modifier.fillMaxWidth().height(48.dp), enabled = canSave && !saving) {
            Text(if (saving) "Saving..." else if (isNew) "Add $item" else "Save changes")
        }
        if (!isNew) {
            TextButton({ confirmDelete = true }, enabled = !saving) { Text("Delete $item") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete $item?") },
            text = { Text(deleteWarning) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep") } },
        )
    }
}
