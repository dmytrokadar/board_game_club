package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun EditReservationScreen(
    topBar: @Composable () -> Unit,
    onDone: () -> Unit,
    vm: EditReservationViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val original by vm.original.collectAsStateWithLifecycle()
    val options by vm.options.collectAsStateWithLifecycle()
    val prefilled by vm.prefilled.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val takenTables by vm.takenTables.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.done.collect { currentOnDone() } }

    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        val saved = original
        val loaded = options
        when {
            saved is Loadable.Failed -> ErrorView(saved.message, modifier)
            loaded is Loadable.Failed -> ErrorView(loaded.message, modifier)
            saved is Loadable.Ready && saved.data == null ->
                EmptyView("Reservation not found", "It may have been deleted.", modifier)
            saved is Loadable.Ready && saved.data != null && loaded is Loadable.Ready && prefilled != null ->
                Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    ScreenTitle("Edit Reservation", "Change the club, date, time, or table.")
                    ReservationFields(
                        form = form,
                        options = loaded.data,
                        takenTables = takenTables,
                        onClub = vm::onClub,
                        onDate = vm::onDate,
                        onTime = vm::onTime,
                        onHours = vm::onHours,
                        onTable = vm::onTable,
                        onGame = vm::onGame,
                    )
                    EditButtons(
                        canSave = !saving && form != prefilled && form.canSave(takenTables),
                        saving = saving,
                        canDelete = !saving && saved.data.canCancel(),
                        onSave = vm::saveChanges,
                        onCancel = onDone,
                        onDelete = vm::delete,
                    )
                }
            else -> LoadingView(modifier)
        }
    }
}

@Composable
private fun EditButtons(
    canSave: Boolean,
    saving: Boolean,
    canDelete: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onCancel, Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
            Button(onSave, Modifier.weight(1f).height(48.dp), enabled = canSave) {
                Text(if (saving) "Saving..." else "Save changes")
            }
        }
        TextButton({ confirmDelete = true }, Modifier.padding(top = 8.dp), enabled = canDelete) { Text("Delete reservation") }
        Text(
            "Cancellation allowed up to $CANCEL_HOURS hours before.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete reservation?") },
            text = { Text("The table will be free for others. This cannot be undone.") },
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
