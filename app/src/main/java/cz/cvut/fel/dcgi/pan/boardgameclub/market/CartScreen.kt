package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
    val state by vm.state.collectAsStateWithLifecycle()
    val sending by vm.sending.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    CartContent(
        state = state,
        sending = sending,
        snackbar = snackbar,
        topBar = topBar,
        onOpen = onOpen,
        onSelect = vm::select,
        onRemove = vm::remove,
        onRemoveOrder = vm::removeOrder,
        onCheckout = vm::checkout,
    )
}

@Composable
fun CartContent(
    state: Loadable<CartUiState>,
    sending: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    onSelect: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onRemoveOrder: (Order) -> Unit,
    onCheckout: () -> Unit,
) {
    val cart = (state as? Loadable.Ready)?.data
    Scaffold(
        topBar = topBar,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (cart != null && cart.items.isNotEmpty()) CheckoutBar(cart.chosen, sending, onCheckout) },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 16.dp)) {
            item { SectionTitle("My Cart") }
            when (state) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(state.message) }
                is Loadable.Ready -> {
                    if (state.data.items.isEmpty()) {
                        item {
                            EmptyView("Your cart is empty", "Add games from the market", icon = Icons.Outlined.ShoppingCart)
                        }
                    }
                    items(state.data.items, key = { it.id }) { item ->
                        CartRow(item, onOpen, onSelect, onRemove, Modifier.animateItem())
                    }
                    if (state.data.orders.isNotEmpty()) {
                        item { SectionTitle("My Orders") }
                    }
                    items(state.data.orders, key = { it.request.id }) { order ->
                        OrderRow(order, onOpen, onRemoveOrder, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun CartRow(
    item: CartItem,
    onOpen: (String) -> Unit,
    onSelect: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier,
) {
    val listing = item.listing
    val title = listing?.title ?: "Product not available"
    ClubListItem(
        title = title,
        line1 = if (listing != null) "${listing.price} CZK" else "It may have been sold or deleted",
        line2 = listing?.let { it.statusText() ?: it.genre },
        imageUrl = listing?.photoUrls?.firstOrNull(),
        modifier = modifier,
        onClick = if (listing != null) ({ onOpen(item.id) }) else null,
        leading = {
            Checkbox(
                checked = item.selected && item.available,
                onCheckedChange = { onSelect(item.id, it) },
                modifier = Modifier.semantics { contentDescription = "Select $title" },
                enabled = item.available,
            )
        },
    ) {
        RemoveButton("Remove $title from cart") { onRemove(item.id) }
    }
}

@Composable
private fun OrderRow(order: Order, onOpen: (String) -> Unit, onRemove: (Order) -> Unit, modifier: Modifier) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val listing = order.listing
    val title = listing?.title ?: "Product not available"
    ClubListItem(
        title = title,
        line1 = if (listing != null) "${listing.price} CZK" else "It may have been sold or deleted",
        line2 = orderStatus(order),
        imageUrl = listing?.photoUrls?.firstOrNull(),
        modifier = modifier,
        onClick = if (listing != null) ({ onOpen(listing.id) }) else null,
    ) {
        RemoveButton("Remove order of $title") { if (order.open) confirm = true else onRemove(order) }
    }

    if (confirm) {
        ConfirmDialog(
            title = "Cancel order?",
            text = "The seller will no longer see your order of $title",
            confirm = "Cancel order",
            dismiss = "Keep",
            onConfirm = { onRemove(order) },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun RemoveButton(description: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(Icons.Outlined.Delete, description, tint = MaterialTheme.colorScheme.primary) }
}

@Composable
private fun CheckoutBar(chosen: List<Listing>, sending: Boolean, onCheckout: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    val total = chosen.sumOf { it.price }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$total CZK", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Button({ confirm = true }, Modifier.height(48.dp), enabled = chosen.isNotEmpty() && !sending) {
                Text(
                    when {
                        sending -> "Sending..."
                        chosen.isEmpty() -> "Checkout"
                        else -> "Checkout (${chosen.size})"
                    },
                )
            }
        }
    }

    if (confirm) {
        ConfirmDialog(
            title = "Order for $total CZK?",
            text = "${chosen.joinToString { it.title }}\n\nThe seller confirms the order first. You pay when you meet",
            confirm = "Order",
            dismiss = "Back",
            onConfirm = onCheckout,
            onDismiss = { confirm = false },
        )
    }
}

private val Order.open: Boolean
    get() = listing != null && listing.status != Listing.STATUS_SOLD && request.status != PurchaseRequest.STATUS_DECLINED

private fun orderStatus(order: Order): String? {
    val listing = order.listing ?: return null
    val accepted = order.request.status == PurchaseRequest.STATUS_ACCEPTED
    return when {
        order.request.status == PurchaseRequest.STATUS_DECLINED -> "The seller declined your order"
        accepted && listing.status == Listing.STATUS_SOLD -> "You bought this game"
        accepted -> "Confirmed. Call the seller to meet"
        listing.status == Listing.STATUS_SOLD -> "Sold to another buyer"
        listing.status == Listing.STATUS_RESERVED -> "Reserved for another buyer"
        else -> "Waiting for the seller"
    }
}
