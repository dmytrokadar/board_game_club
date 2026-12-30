package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.OPENING_HOURS
import cz.cvut.fel.dcgi.pan.boardgameclub.data.toLocalDateTime
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.koin.androidx.compose.koinViewModel

private val DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

@Composable
fun NewsDetailScreen(
    topBar: @Composable () -> Unit,
    onOpenMap: (String) -> Unit,
    vm: NewsDetailViewModel = koinViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    NewsDetailContent(state, topBar, onOpenMap)
}

@Composable
fun NewsDetailContent(state: Loadable<NewsDetailUiState?>, topBar: @Composable () -> Unit, onOpenMap: (String) -> Unit) {
    Scaffold(topBar = topBar) { pad ->
        val modifier = Modifier.padding(pad)
        when (state) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(state.message, modifier)
            is Loadable.Ready -> {
                val detail = state.data
                if (detail == null) {
                    EmptyView("News not found", "It may have been deleted", modifier)
                } else {
                    NewsDetail(detail, onOpenMap, modifier)
                }
            }
        }
    }
}

@Composable
private fun NewsDetail(detail: NewsDetailUiState, onOpenMap: (String) -> Unit, modifier: Modifier) {
    val news = detail.news
    val hasImage = !news.imageUrl.isNullOrBlank()
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        ClubCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Column {
                Column(Modifier.padding(16.dp)) {
                    Text(news.title, style = MaterialTheme.typography.titleLarge, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    news.createdAt?.let {
                        Text(it.toLocalDateTime().format(DAY), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (hasImage) {
                    AsyncImage(news.imageUrl, null, Modifier.fillMaxWidth().height(188.dp), contentScale = ContentScale.Crop)
                }
                Text(
                    news.description,
                    Modifier.padding(start = 16.dp, end = 16.dp, top = if (hasImage) 16.dp else 0.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        detail.club?.let { club ->
            SectionTitle("Where")
            ClubListItem(club.name, club.address, OPENING_HOURS, null, onClick = { onOpenMap(club.id) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Show ${club.name} on the map")
            }
        }
    }
}
