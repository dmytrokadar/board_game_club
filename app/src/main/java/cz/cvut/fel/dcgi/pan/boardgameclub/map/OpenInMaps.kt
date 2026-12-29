package cz.cvut.fel.dcgi.pan.boardgameclub.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club

fun Context.openDirections(club: Club): Boolean {
    val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${club.lat},${club.lng}")
    return try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
