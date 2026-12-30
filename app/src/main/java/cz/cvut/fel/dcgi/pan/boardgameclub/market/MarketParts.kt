package cz.cvut.fel.dcgi.pan.boardgameclub.market

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

fun Listing.statusText(): String? = when (status) {
    Listing.STATUS_RESERVED -> "Reserved"
    Listing.STATUS_SOLD -> "Sold"
    else -> null
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, dismiss: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton({
                onDismiss()
                onConfirm()
            }) { Text(confirm) }
        },
        dismissButton = { TextButton(onDismiss) { Text(dismiss) } },
    )
}

@Composable
fun rememberDialer(onMissing: () -> Unit): (String) -> Unit {
    val context = LocalContext.current
    return remember(context, onMissing) {
        { phone ->
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
            } catch (_: ActivityNotFoundException) {
                onMissing()
            }
        }
    }
}
