package cz.cvut.fel.dcgi.pan.boardgameclub.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SalesScreen(
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    vm: SalesViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    SalesContent(
        state = state,
        saving = saving,
        snackbar = snackbar,
        topBar = topBar,
        onOpen = onOpen,
        onAccept = vm::accept,
        onDecline = vm::decline,
        onSold = vm::markSold,
        onCancel = vm::cancel,
        onCall = rememberDialer(vm::onDialerMissing),
    )
}

@Composable
fun SalesContent(
    state: Loadable<SalesUiState>,
    saving: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onOpen: (String) -> Unit,
    onAccept: (PurchaseRequest) -> Unit,
    onDecline: (PurchaseRequest) -> Unit,
    onSold: (Sale) -> Unit,
    onCancel: (Sale) -> Unit,
    onCall: (String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 16.dp)) {
            item { ScreenTitle("My Sales") }
            when (state) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(state.message) }
                is Loadable.Ready -> {
                    val sales = state.data
                    if (sales.newOrders.isEmpty() && sales.meetups.isEmpty() && sales.sold.isEmpty()) {
                        item { EmptyView("No sales yet", "Orders for your games will appear here", icon = Icons.Outlined.Sell) }
                    }
                    section("New Orders", sales.newOrders) { sale, modifier ->
                        OrderCard(sale, saving, onOpen, onAccept, onDecline, modifier)
                    }
                    section("Waiting for Meetup", sales.meetups) { sale, modifier ->
                        MeetupCard(sale, saving, onOpen, onSold, onCancel, onCall, modifier)
                    }
                    section("Sold", sales.sold) { sale, modifier ->
                        SaleCard(sale, sale.buyer?.let { "Sold to @${it.username}" }, onOpen, modifier)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.section(title: String, sales: List<Sale>, card: @Composable (Sale, Modifier) -> Unit) {
    if (sales.isEmpty()) return
    item { SectionTitle(title) }
    items(sales, key = { it.request?.id ?: it.listing.id }) { card(it, Modifier.animateItem()) }
}

@Composable
private fun OrderCard(
    sale: Sale,
    saving: Boolean,
    onOpen: (String) -> Unit,
    onAccept: (PurchaseRequest) -> Unit,
    onDecline: (PurchaseRequest) -> Unit,
    modifier: Modifier,
) {
    val request = sale.request ?: return
    SaleCard(sale, "${buyerName(sale)} wants to buy it", onOpen, modifier) {
        SaleButtons("Accept", "Decline", saving, onConfirm = { onAccept(request) }, onDismiss = { onDecline(request) })
    }
}

@Composable
private fun MeetupCard(
    sale: Sale,
    saving: Boolean,
    onOpen: (String) -> Unit,
    onSold: (Sale) -> Unit,
    onCancel: (Sale) -> Unit,
    onCall: (String) -> Unit,
    modifier: Modifier,
) {
    var confirmSold by rememberSaveable { mutableStateOf(false) }
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    val title = sale.listing.title
    val phone = sale.buyer?.phone.orEmpty()
    val status = when {
        sale.request == null -> "The buyer cancelled the order"
        phone.isBlank() -> "Meet ${buyerName(sale)}. No phone number"
        else -> "Meet ${buyerName(sale)}"
    }

    SaleCard(
        sale, status, onOpen, modifier,
        trailing = {
            if (phone.isNotBlank()) {
                IconButton({ onCall(phone) }) {
                    Icon(Icons.Outlined.Phone, "Call ${buyerName(sale)}", tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
    ) {
        if (sale.request == null) {
            Button({ onCancel(sale) }, Modifier.fillMaxWidth(), enabled = !saving) { Text("Sell again") }
        } else {
            SaleButtons("Mark as sold", "Cancel", saving, onConfirm = { confirmSold = true }, onDismiss = { confirmCancel = true })
        }
    }

    if (confirmSold) {
        ConfirmDialog(
            title = "Mark as sold?",
            text = "$title will disappear from the market. You cannot undo this",
            confirm = "Mark as sold",
            dismiss = "Back",
            onConfirm = { onSold(sale) },
            onDismiss = { confirmSold = false },
        )
    }
    if (confirmCancel) {
        ConfirmDialog(
            title = "Cancel sale?",
            text = "The order will be declined and $title will be for sale again",
            confirm = "Cancel sale",
            dismiss = "Keep",
            onConfirm = { onCancel(sale) },
            onDismiss = { confirmCancel = false },
        )
    }
}

@Composable
private fun SaleCard(
    sale: Sale,
    status: String?,
    onOpen: (String) -> Unit,
    modifier: Modifier,
    trailing: @Composable () -> Unit = {},
    buttons: (@Composable () -> Unit)? = null,
) {
    val listing = sale.listing
    ClubListItem(
        title = listing.title,
        line1 = "${listing.price} CZK",
        line2 = status,
        imageUrl = listing.photoUrls.firstOrNull(),
        modifier = modifier,
        onClick = { onOpen(listing.id) },
        footer = {
            if (buttons != null) Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) { buttons() }
        },
        trailing = trailing,
    )
}

@Composable
private fun SaleButtons(confirm: String, dismiss: String, saving: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onDismiss, Modifier.weight(1f), enabled = !saving) { Text(dismiss) }
        Button(onConfirm, Modifier.weight(1f), enabled = !saving) { Text(confirm) }
    }
}

private fun buyerName(sale: Sale): String = sale.buyer?.let { "@${it.username}" } ?: "A former member"
