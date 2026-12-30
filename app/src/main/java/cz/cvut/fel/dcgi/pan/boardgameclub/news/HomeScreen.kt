package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.games.FavouriteButton
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.market.statusText
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EditButton
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onOpenNews: (String) -> Unit,
    onEditNews: (String?) -> Unit,
    onEditReservation: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onEditListing: (String?) -> Unit,
    onOpenSales: () -> Unit,
    vm: HomeViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val news by vm.news.collectAsStateWithLifecycle()
    val reservations by vm.reservations.collectAsStateWithLifecycle()
    val collection by vm.collection.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    HomeContent(
        news = news,
        reservations = reservations,
        collection = collection,
        products = products,
        admin = profile?.admin == true,
        snackbar = snackbar,
        topBar = topBar,
        onOpenNews = onOpenNews,
        onEditNews = onEditNews,
        onEditReservation = onEditReservation,
        onOpenGame = onOpenGame,
        onFavourite = { id, favourite -> profile?.let { vm.setFavorite(it.uid, id, favourite) } },
        onOpenListing = onOpenListing,
        onEditListing = onEditListing,
        onOpenSales = onOpenSales,
    )
}

@Composable
fun HomeContent(
    news: Loadable<List<News>>,
    reservations: Loadable<List<ReservationItem>>,
    collection: Loadable<List<Game>>,
    products: Loadable<List<ProductItem>>,
    admin: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onOpenNews: (String) -> Unit,
    onEditNews: (String?) -> Unit,
    onEditReservation: (String) -> Unit,
    onOpenGame: (String) -> Unit,
    onFavourite: (String, Boolean) -> Unit,
    onOpenListing: (String) -> Unit,
    onEditListing: (String?) -> Unit,
    onOpenSales: () -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 16.dp)) {
            item { SectionTitle("Club News") }
            item { NewsCarousel(news, admin, onOpenNews, onEditNews) }

            item { SectionTitle("My Reservations") }
            section(reservations, "You have no upcoming reservations") { item ->
                val r = item.reservation
                ClubListItem(
                    title = r.clubName,
                    line1 = item.address.ifBlank { null },
                    line2 = reservationTime(r.startAt, r.endAt, r.tableNumber),
                    imageUrl = null,
                    onClick = { onEditReservation(r.id) },
                ) {
                    EditButton("Edit reservation at ${r.clubName}") { onEditReservation(r.id) }
                }
            }

            item { SectionTitle("My Collection") }
            section(collection, "Star games in the library to add them here") { game ->
                ClubListItem(
                    title = game.name,
                    line1 = if (game.available) "Available" else "Borrowed",
                    line2 = game.genre,
                    imageUrl = game.imageUrl,
                    onClick = { onOpenGame(game.id) },
                ) {
                    FavouriteButton(game.name, true) { onFavourite(game.id, it) }
                }
            }

            item { SectionTitle("My Products") }
            item { SalesCard((products as? Loadable.Ready)?.data.orEmpty().sumOf { it.newOrders }, onOpenSales) }
            section(products, "You are not selling any games yet") { item ->
                val listing = item.listing
                ClubListItem(
                    title = listing.title,
                    line1 = "${listing.price} CZK",
                    line2 = productStatus(item),
                    imageUrl = listing.photoUrls.firstOrNull(),
                    onClick = { onOpenListing(listing.id) },
                ) {
                    EditButton("Edit ${listing.title}") { onEditListing(listing.id) }
                }
            }
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton({ onEditListing(null) }) {
                        Text("Add new product", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Icon(Icons.Outlined.AddCircleOutline, null, Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesCard(newOrders: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (newOrders > 0) colors.primary else colors.surfaceContainerLowest,
            contentColor = if (newOrders > 0) colors.onPrimary else colors.onSurface,
        ),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Sell, null)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("My Sales", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (newOrders > 0) ordersText(newOrders) else "No new orders", style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null)
        }
    }
}

private fun <T> LazyListScope.section(
    data: Loadable<List<T>>,
    emptyText: String,
    row: @Composable (T) -> Unit,
) {
    when (data) {
        Loadable.Loading -> item { SectionProgress() }
        is Loadable.Failed -> item { SectionHint("Could not load. Check your connection") }
        is Loadable.Ready -> {
            if (data.data.isEmpty()) item { SectionHint(emptyText) }
            items(data.data) { row(it) }
        }
    }
}

@Composable
private fun SectionProgress() {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp))
    }
}

@Composable
private fun SectionHint(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NewsCarousel(
    news: Loadable<List<News>>,
    admin: Boolean,
    onOpen: (String) -> Unit,
    onEdit: (String?) -> Unit,
) {
    when (news) {
        Loadable.Loading -> SectionProgress()
        is Loadable.Failed -> SectionHint("Could not load news. Check your connection")
        is Loadable.Ready -> {
            if (news.data.isEmpty() && !admin) {
                SectionHint("No club news yet")
                return
            }
            val state = rememberLazyListState()
            LazyRow(
                state = state,
                flingBehavior = rememberSnapFlingBehavior(state),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (admin) {
                    item { AddNewsCard({ onEdit(null) }, Modifier.fillParentMaxWidth(0.85f)) }
                }
                items(news.data, key = { it.id }) { item ->
                    Box(Modifier.fillParentMaxWidth(0.85f)) {
                        NewsCard(item, { onOpen(item.id) }, Modifier.fillMaxWidth())
                        if (admin) {
                            EditButton("Edit ${item.title}", Modifier.align(Alignment.TopEnd).padding(8.dp)) { onEdit(item.id) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddNewsCard(onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick,
        modifier.height(160.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            val red = MaterialTheme.colorScheme.primary
            Text("Add News", color = red, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Add information about events, club news, and more",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(Icons.Outlined.AddCircleOutline, null, Modifier.size(28.dp), tint = red)
        }
    }
}

@Composable
private fun NewsCard(news: News, onClick: () -> Unit, modifier: Modifier) {
    val hasImage = !news.imageUrl.isNullOrBlank()
    val textColor = if (hasImage) Color.White else MaterialTheme.colorScheme.onSurface
    Card(
        onClick,
        modifier.height(160.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (hasImage) {
                AsyncImage(news.imageUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))),
                    ),
                )
            }
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text(
                    news.title,
                    color = textColor,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (news.subtitle.isNotBlank()) {
                    Text(
                        news.subtitle,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("EEE, MMM d")
private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private fun reservationTime(start: Timestamp?, end: Timestamp?, table: Int): String {
    val zone = ZoneId.systemDefault()
    val from = start?.toDate()?.toInstant()?.atZone(zone) ?: return "Table $table"
    val to = end?.toDate()?.toInstant()?.atZone(zone)
    val hours = if (to == null) timeFormat.format(from) else "${timeFormat.format(from)} - ${timeFormat.format(to)}"
    return "${dayFormat.format(from)}   $hours   Table $table"
}

private fun productStatus(item: ProductItem): String =
    item.listing.statusText() ?: if (item.newOrders > 0) ordersText(item.newOrders) else item.listing.genre

private fun ordersText(count: Int): String = if (count == 1) "1 new order" else "$count new orders"
