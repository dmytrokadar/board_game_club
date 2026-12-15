package cz.cvut.fel.dcgi.pan.boardgameclub.reservations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubTable
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val DURATIONS = 1..6

data class ReservationForm(
    val club: Club? = null,
    val start: LocalDateTime = nextFullHour(),
    val hours: Int = 2,
    val table: ClubTable? = null,
    val game: Game? = null,
) {
    val end: LocalDateTime get() = start.plusHours(hours.toLong())
    val startAt: Timestamp get() = start.toTimestamp()
    val endAt: Timestamp get() = end.toTimestamp()

    fun canSave(takenTables: Set<Int>): Boolean = club != null && table != null && table.number !in takenTables
}

data class ReserveOptions(val clubs: List<Club>, val games: List<Game>)

private fun nextFullHour(): LocalDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS).plusHours(1)

private fun LocalDateTime.toTimestamp() = Timestamp(atZone(ZoneId.systemDefault()).toInstant())

fun Timestamp.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(toInstant(), ZoneId.systemDefault())

/** What a new and an edited reservation share: the form, its options and the tables that are taken. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ReservationFormViewModel(
    protected val reservations: ReservationRepository,
    clubs: ClubRepository,
    games: GameRepository,
    /** The edited reservation, which does not block its own table. Null for a new one. */
    private val editedId: String? = null,
) : ViewModel() {
    protected val _form = MutableStateFlow(ReservationForm())
    val form: StateFlow<ReservationForm> = _form.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    protected val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val options: StateFlow<Loadable<ReserveOptions>> =
        combine(clubs.clubs(), games.games(), ::ReserveOptions).asLoadable(viewModelScope)

    private val clubReservations = _form
        .map { it.club?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            // Without this list no table is marked as taken, but the repository still checks on the server.
            if (id == null) flowOf(emptyList()) else reservations.clubReservations(id).catch { emit(emptyList()) }
        }

    /** Numbers of the tables that are taken at the chosen club and time. */
    val takenTables: StateFlow<Set<Int>> = combine(clubReservations, _form) { all, form ->
        all.filter { it.id != editedId && it.overlaps(form.startAt, form.endAt) }.map { it.tableNumber }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Another club has other tables, and may not have the game.
    fun onClub(club: Club) = _form.update {
        if (it.club?.id == club.id) it
        else it.copy(club = club, table = null, game = it.game?.takeIf { game -> club.id in game.clubIds })
    }

    fun onDate(date: LocalDate) = _form.update { it.copy(start = date.atTime(it.start.toLocalTime())) }

    fun onTime(time: LocalTime) = _form.update { it.copy(start = it.start.toLocalDate().atTime(time)) }

    fun onHours(hours: Int) = _form.update { it.copy(hours = hours) }

    fun onTable(table: ClubTable) = _form.update { it.copy(table = table) }

    fun onGame(game: Game?) = _form.update { it.copy(game = game) }

    /** Checks the form, runs [write] with the reservation made from it, and tells the user when it fails. */
    protected fun save(uid: String, write: suspend (Reservation) -> Unit) {
        val form = _form.value
        val club = form.club ?: return
        val table = form.table ?: return
        if (_saving.value) return
        if (form.start <= LocalDateTime.now()) {
            _messages.tryEmit("This time has already passed. Choose a later one.")
            return
        }
        val reservation = Reservation(
            id = editedId.orEmpty(),
            userId = uid,
            clubId = club.id,
            clubName = club.name,
            tableNumber = table.number,
            startAt = form.startAt,
            endAt = form.endAt,
            gameName = form.game?.name.orEmpty(),
        )
        viewModelScope.launch {
            _saving.value = true
            try {
                write(reservation)
            } catch (e: CancellationException) {
                throw e
            } catch (e: TableTakenException) {
                _messages.tryEmit("Table ${table.number} is already reserved at that time. Choose another table or time.")
            } catch (e: Exception) {
                _messages.tryEmit("Could not save the reservation. Check your connection and try again.")
            } finally {
                _saving.value = false
            }
        }
    }
}
