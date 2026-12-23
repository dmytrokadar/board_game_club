package cz.cvut.fel.dcgi.pan.boardgameclub.market

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun ListingDetailScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onEdit: (String) -> Unit,
    vm: ListingDetailViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val state by vm.state.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    ListingDetailContent(
        state = state,
        profile = profile,
        snackbar = snackbar,
        topBar = topBar,
        onEdit = onEdit,
        onCart = { inCart -> profile?.let { vm.setInCart(it.uid, inCart) } },
        onCall = { phone ->
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
            } catch (_: ActivityNotFoundException) {
                vm.onDialerMissing()
            }
        },
    )
}

@Composable
fun ListingDetailContent(
    state: Loadable<ListingDetailUiState?>,
    profile: UserProfile?,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onEdit: (String) -> Unit,
    onCart: (Boolean) -> Unit,
    onCall: (String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        when (state) {
            Loadable.Loading -> LoadingView(modifier)
            is Loadable.Failed -> ErrorView(state.message, modifier)
            is Loadable.Ready -> {
                val detail = state.data
                if (detail == null) {
                    EmptyView("Product not found", "It may have been sold or deleted", modifier)
                } else {
                    ListingDetail(detail, profile, onEdit, onCart, onCall, modifier)
                }
            }
        }
    }
}

@Composable
private fun ListingDetail(
    detail: ListingDetailUiState,
    profile: UserProfile?,
    onEdit: (String) -> Unit,
    onCart: (Boolean) -> Unit,
    onCall: (String) -> Unit,
    modifier: Modifier,
) {
    val listing = detail.listing
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        ClubCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Column {
                Row(Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(listing.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        detail.seller?.let { Text("@${it.username}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    when (profile?.uid) {
                        null -> Unit
                        listing.sellerId -> IconButton({ onEdit(listing.id) }) {
                            Icon(Icons.Outlined.Edit, "Edit ${listing.title}", tint = MaterialTheme.colorScheme.primary)
                        }
                        else -> CartButton(listing.title, listing.id in profile.cartListingIds, onCart)
                    }
                }
                val photo = listing.photoUrls.firstOrNull()
                if (photo != null) {
                    AsyncImage(photo, null, Modifier.fillMaxWidth().height(188.dp), contentScale = ContentScale.Crop)
                }
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = if (photo == null) 0.dp else 12.dp, bottom = 12.dp)) {
                    Text("${listing.price} CZK", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (listing.description.isNotBlank()) {
                        Text(
                            listing.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    detail.seller?.let { SellerContact(it, onCall) }
                }
            }
        }

        if (detail.clubs.isNotEmpty()) {
            SectionTitle("Locations for Meetup")
            detail.clubs.forEach { club -> ClubListItem(club.name, club.address, null, null) }
        }
    }
}

@Composable
private fun SellerContact(seller: UserProfile, onCall: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconText(Icons.Outlined.SentimentSatisfied, seller.name, Modifier.weight(1f))
        if (seller.phone.isNotBlank()) {
            TextButton({ onCall(seller.phone) }, contentPadding = PaddingValues(0.dp)) {
                IconText(Icons.Outlined.Phone, seller.phone)
            }
        }
    }
}

@Composable
private fun IconText(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
