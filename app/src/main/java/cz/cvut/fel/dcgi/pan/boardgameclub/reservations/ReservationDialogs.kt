package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

data class Choice<T>(
    val value: T,
    val title: String,
    val subtitle: String?,
    val selected: Boolean,
    val enabled: Boolean = true,
)

@Composable
fun <T> ChoiceDialog(title: String, choices: List<Choice<T>>, onChoose: (T) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    ChoiceRow(choice) {
                        onChoose(choice.value)
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ChoiceRow(choice: Choice<*>, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(choice.selected, choice.enabled, Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp)
            .alpha(if (choice.enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(choice.selected, onClick = null, enabled = choice.enabled)
        Column(Modifier.padding(start = 16.dp)) {
            Text(choice.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (choice.subtitle != null) Text(choice.subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// The date picker counts in UTC midnights.
private fun LocalDate.toPickerMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private object FromToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= LocalDate.now().toPickerMillis()
    override fun isSelectableYear(year: Int) = year >= LocalDate.now().year
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(date: LocalDate, onDate: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(date.toPickerMillis(), selectableDates = FromToday)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    onDismiss()
                },
                enabled = state.selectedDateMillis != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) { DatePicker(state, Modifier.verticalScroll(rememberScrollState())) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(time: LocalTime, onTime: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start time") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state)
            }
        },
        confirmButton = {
            TextButton({
                onTime(LocalTime.of(state.hour, state.minute))
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
