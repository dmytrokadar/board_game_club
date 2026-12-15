package cz.cvut.fel.dcgi.pan.boardgameclub.data

import com.google.firebase.Timestamp
import java.time.LocalDateTime
import java.time.ZoneId

/** The time of this phone. Firestore keeps moments; the screens show the local date and time. */
fun Timestamp.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(toInstant(), ZoneId.systemDefault())

fun LocalDateTime.toTimestamp() = Timestamp(atZone(ZoneId.systemDefault()).toInstant())
