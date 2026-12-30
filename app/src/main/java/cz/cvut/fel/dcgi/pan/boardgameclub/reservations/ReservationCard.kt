package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EditButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
private val DAY_AND_TIME = DateTimeFormatter.ofPattern("EEE, HH:mm", Locale.ENGLISH)
private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

@Composable
fun ReservationCard(reservation: Reservation, address: String?, onEdit: () -> Unit) {
    val start = reservation.startAt?.toLocalDateTime() ?: return
    val end = reservation.endAt?.toLocalDateTime() ?: return
    ClubListItem(
        title = reservation.clubName,
        line1 = address,
        line2 = "${start.format(DAY_AND_TIME)} - ${end.format(TIME)}   Table ${reservation.tableNumber}",
        imageUrl = null,
        onClick = onEdit,
        image = { DateTile(start.toLocalDate()) },
    ) {
        EditButton("Edit reservation at ${reservation.clubName}", onClick = onEdit)
    }
}

@Composable
private fun DateTile(date: LocalDate) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.size(64.dp).background(colors.primary, RoundedCornerShape(8.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            color = colors.onPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(date.format(MONTH), color = colors.onPrimary, style = MaterialTheme.typography.labelMedium)
    }
}
