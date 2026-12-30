package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.NewsDetailRoute
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.asLoadable
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

data class NewsDetailUiState(val news: News, val club: Club?)

class NewsDetailViewModel(
    savedStateHandle: SavedStateHandle,
    repository: NewsRepository,
    clubs: ClubRepository,
) : ViewModel() {
    private val id: String = savedStateHandle.toRoute<NewsDetailRoute>().id

    val state: StateFlow<Loadable<NewsDetailUiState?>> = combine(repository.news(id), clubs.clubs()) { news, clubs ->
        news?.let { NewsDetailUiState(it, clubs.find { club -> club.id == it.clubId }) }
    }.asLoadable(viewModelScope)
}
