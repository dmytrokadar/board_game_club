package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.games.ALL_GENRES
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GenreChips
import cz.cvut.fel.dcgi.pan.boardgameclub.games.SearchField
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EditButton
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun MarketScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    onEdit: (String?) -> Unit,
    vm: MarketViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val listings by vm.listings.collectAsStateWithLifecycle()
    val ordered by vm.ordered.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val genre by vm.genre.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    MarketContent(
        listings = listings,
        query = query,
        genre = genre,
        uid = profile?.uid,
        cart = profile?.cartListingIds.orEmpty().toSet(),
        ordered = ordered,
        snackbar = snackbar,
        topBar = topBar,
        onQuery = vm::onQuery,
        onGenre = vm::onGenre,
        onOpen = onOpen,
        onEdit = onEdit,
        onCart = { id, inCart -> profile?.let { vm.setInCart(it.uid, id, inCart) } },
    )
}

@Composable
fun MarketContent(
    listings: Loadable<List<Listing>>,
    query: String,
    genre: String,
    uid: String?,
    cart: Set<String>,
    ordered: Set<String>,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onQuery: (String) -> Unit,
    onGenre: (String) -> Unit,
    onOpen: (String) -> Unit,
    onEdit: (String?) -> Unit,
    onCart: (String, Boolean) -> Unit,
) {
    Scaffold(
        topBar = topBar,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEdit(null) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Outlined.Add, "Sell a game")
            }
        },
        floatingActionButtonPosition = FabPosition.Start,
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 88.dp)) {
            item { ScreenTitle("Club Market", "Find out what board games other players are selling, and sell your own.") }
            item { SearchField(query, onQuery) }
            item { SectionTitle("Filter catalogue") }
            item { GenreChips(genre, onGenre) }
            item { SectionTitle("Games for Sale") }
            when (listings) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(listings.message) }
                is Loadable.Ready -> {
                    if (listings.data.isEmpty()) {
                        item { NoListings(filtered = query.isNotBlank() || genre != ALL_GENRES) }
                    }
                    items(listings.data, key = { it.id }) { listing ->
                        ClubListItem(
                            title = listing.title,
                            line1 = "${listing.price} CZK",
                            line2 = listing.genre,
                            imageUrl = listing.photoUrls.firstOrNull(),
                            modifier = Modifier.animateItem(),
                            onClick = { onOpen(listing.id) },
                        ) {
                            if (listing.sellerId == uid) {
                                EditButton("Edit ${listing.title}") { onEdit(listing.id) }
                            } else {
                                CartButton(listing.title, listing.id in cart, listing.id in ordered) { onCart(listing.id, it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoListings(filtered: Boolean) {
    if (filtered) {
        EmptyView("No games found", "Try another name or genre", icon = Icons.Outlined.SearchOff)
    } else {
        EmptyView("No games for sale yet", "Tap + to sell the first one", icon = Icons.Outlined.Storefront)
    }
}

@Composable
fun CartButton(title: String, inCart: Boolean, ordered: Boolean, onChange: (Boolean) -> Unit) {
    if (ordered) {
        Text("Ordered", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        return
    }
    IconToggleButton(checked = inCart, onCheckedChange = onChange) {
        Icon(
            Icons.Outlined.ShoppingCart,
            if (inCart) "Remove $title from cart" else "Add $title to cart",
            tint = if (inCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
