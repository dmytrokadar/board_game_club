package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun CartScreen(
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    vm: CartViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val items by vm.items.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    CartContent(items, snackbar, topBar, onOpen, onRemove = vm::remove)
}

@Composable
fun CartContent(
    items: Loadable<List<CartItem>>,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 16.dp)) {
            item { SectionTitle("My Cart") }
            when (items) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(items.message) }
                is Loadable.Ready -> {
                    if (items.data.isEmpty()) {
                        item {
                            EmptyView("Your cart is empty", "Add games from the market", icon = Icons.Outlined.ShoppingCart)
                        }
                    }
                    items(items.data, key = { it.id }) { item ->
                        CartRow(item, onOpen, onRemove, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun CartRow(item: CartItem, onOpen: (String) -> Unit, onRemove: (String) -> Unit, modifier: Modifier) {
    val listing = item.listing
    ClubListItem(
        title = listing?.title ?: "Product not available",
        line1 = if (listing != null) "${listing.price} CZK" else "It may have been sold or deleted",
        line2 = listing?.genre,
        imageUrl = listing?.photoUrls?.firstOrNull(),
        modifier = modifier,
        onClick = if (listing != null) ({ onOpen(item.id) }) else null,
    ) {
        IconButton({ onRemove(item.id) }) {
            Icon(
                Icons.Outlined.Delete,
                "Remove ${listing?.title ?: "product"} from cart",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
