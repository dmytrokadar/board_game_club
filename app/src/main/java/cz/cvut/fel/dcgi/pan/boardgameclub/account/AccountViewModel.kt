package cz.cvut.fel.dcgi.pan.boardgameclub.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.cvut.fel.dcgi.pan.boardgameclub.data.SeedRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AccountViewModel(private val seed: SeedRepository) : ViewModel() {
    private val _seeding = MutableStateFlow(false)
    val seeding: StateFlow<Boolean> = _seeding.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun loadDemoData() {
        viewModelScope.launch {
            _seeding.value = true
            val message = try {
                seed.seed()
                "Clubs, games, events and news are loaded."
            } catch (e: Exception) {
                "Could not load the data: ${e.message}"
            }
            _seeding.value = false
            _messages.emit(message)
        }
    }
}
