package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubTable
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val DATE = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
private val WEEKDAY = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)
private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

private val DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

private const val COLLAPSED_COUNT = 2

private enum class Picker { Club, Date, Time, Table, Game }

@Composable
fun ReserveScreen(
    topBar: @Composable () -> Unit,
    onEdit: (String) -> Unit,
    vm: ReserveViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val options by vm.options.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val takenTables by vm.takenTables.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val myReservations by vm.myReservations.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        when (val loaded = options) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(loaded.message, modifier)
            is Loadable.Ready -> if (loaded.data.clubs.isEmpty()) {
                EmptyView("No clubs yet", "Tables can be reserved once a club is added.", modifier)
            } else {
                Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    ScreenTitle("Reserve a Table", "Choose a club location, date, time, and table for your next session.")
                    MyReservations(myReservations, onEdit)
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
                    Button(
                        onClick = vm::confirm,
                        enabled = !saving && form.canSave(takenTables),
                        modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp),
                    ) { Text(if (saving) "Saving..." else "Confirm Reservation") }
                }
            }
        }
    }
}

/** The user's coming reservations. Only the next ones are shown at first, so that the form stays close. */
@Composable
private fun MyReservations(reservations: List<Reservation>, onEdit: (String) -> Unit) {
    if (reservations.isEmpty()) return
    var showAll by rememberSaveable { mutableStateOf(false) }
    SectionTitle("My Reservations")
    reservations.take(if (showAll) reservations.size else COLLAPSED_COUNT).forEach { reservation ->
        ClubCard(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = { onEdit(reservation.id) },
        ) {
            ListItem(
                headlineContent = { Text(reservation.clubName, fontWeight = FontWeight.Bold) },
                supportingContent = { Text("${reservation.timeText()}\nTable ${reservation.tableNumber}") },
                trailingContent = { Icon(Icons.Outlined.Edit, "Edit reservation", tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            )
        }
    }
    if (reservations.size > COLLAPSED_COUNT) {
        TextButton({ showAll = !showAll }, Modifier.padding(horizontal = 8.dp)) {
            Text(if (showAll) "Show less" else "Show all (${reservations.size})")
        }
    }
}

private fun Reservation.timeText(): String {
    val start = startAt?.toLocalDateTime() ?: return ""
    val end = endAt?.toLocalDateTime() ?: return ""
    return "${start.format(DAY)} ${start.format(TIME)} - ${end.format(TIME)}"
}

/** The fields of a reservation with their picker dialogs, without the title and the buttons. */
@Composable
fun ReservationFields(
    form: ReservationForm,
    options: ReserveOptions,
    takenTables: Set<Int>,
    onClub: (Club) -> Unit,
    onDate: (LocalDate) -> Unit,
    onTime: (LocalTime) -> Unit,
    onHours: (Int) -> Unit,
    onTable: (ClubTable) -> Unit,
    onGame: (Game?) -> Unit,
) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val close = { picker = null }
    val tableTaken = form.table != null && form.table.number in takenTables

    SectionTitle("Club Location")
    PickerRow(
        Icons.Outlined.Storefront,
        form.club?.name ?: "Choose a club",
        form.club?.let { "${it.address}\n${it.openingHours}" },
    ) { picker = Picker.Club }

    SectionTitle("Date")
    PickerRow(Icons.Outlined.CalendarMonth, form.start.format(DATE), form.start.format(WEEKDAY)) { picker = Picker.Date }

    SectionTitle("Start Time")
    PickerRow(Icons.Outlined.Schedule, form.start.format(TIME), "Until ${form.end.format(TIME)}") { picker = Picker.Time }

    SectionTitle("Reservation Duration")
    DurationChips(form.hours, onHours)

    SectionTitle("Table Size")
    PickerRow(
        Icons.Outlined.TableRestaurant,
        form.table?.let { "Table ${it.number}" } ?: "Choose a table",
        when {
            form.club == null -> "Choose a club first"
            tableTaken -> "Already reserved at this time"
            else -> form.table?.people()
        },
        enabled = form.club != null,
        error = tableTaken,
    ) { picker = Picker.Table }

    SectionTitle("Game (Optional)")
    PickerRow(Icons.Outlined.Casino, form.game?.name ?: "No game", form.game?.genre) { picker = Picker.Game }
    Spacer(Modifier.height(8.dp))

    when (picker) {
        Picker.Club -> ChoiceDialog(
            "Club location",
            options.clubs.map { Choice(it, it.name, it.address, selected = it.id == form.club?.id) },
            onChoose = onClub,
            onDismiss = close,
        )
        Picker.Date -> DateDialog(form.start.toLocalDate(), onDate, close)
        Picker.Time -> TimeDialog(form.start.toLocalTime(), onTime, close)
        Picker.Table -> ChoiceDialog(
            "Table",
            form.club?.tables.orEmpty().map {
                val taken = it.number in takenTables
                Choice(
                    it,
                    "Table ${it.number}",
                    if (taken) "Already reserved at this time" else it.people(),
                    selected = it.number == form.table?.number,
                    enabled = !taken,
                )
            },
            onChoose = onTable,
            onDismiss = close,
        )
        Picker.Game -> ChoiceDialog(
            "Game",
            listOf(Choice<Game?>(null, "No game", null, selected = form.game == null)) +
                options.games.filter { form.club == null || form.club.id in it.clubIds }
                    .map { Choice(it, it.name, it.genre, selected = it.id == form.game?.id) },
            onChoose = onGame,
            onDismiss = close,
        )
        null -> Unit
    }
}

private fun ClubTable.people() = "$minPeople-$maxPeople people"

@Composable
private fun PickerRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    enabled: Boolean = true,
    error: Boolean = false,
    onClick: () -> Unit,
) {
    ClubCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), onClick = if (enabled) onClick else null) {
        ListItem(
            headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
            supportingContent = subtitle?.let {
                { Text(it, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
            trailingContent = if (enabled) ({ Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }) else null,
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        )
    }
}

@Composable
private fun DurationChips(selected: Int, onHours: (Int) -> Unit) {
    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DURATIONS.forEach { hours ->
            FilterChip(
                selected = hours == selected,
                onClick = { onHours(hours) },
                label = { Text("$hours h") },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}
