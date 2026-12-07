package cz.cvut.fel.dcgi.pan.boardgameclub.ui

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Failed(val message: String) : Loadable<Nothing>
    data class Ready<T>(val data: T) : Loadable<T>
}

fun <T> Flow<T>.asLoadable(scope: CoroutineScope): StateFlow<Loadable<T>> =
    map<T, Loadable<T>> { Loadable.Ready(it) }
        .catch { emit(Loadable.Failed(it.message ?: "Check your connection and try again.")) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), Loadable.Loading)
