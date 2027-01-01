package cz.cvut.fel.dcgi.pan.boardgameclub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserProfile

@Composable
fun ClubTopBar(
    profile: UserProfile?,
    onAccount: () -> Unit,
    onCart: () -> Unit,
    onNotifications: () -> Unit,
    cartOpen: Boolean,
    notificationsOpen: Boolean,
    unreadNotifications: Int,
    onBack: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(start = 8.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        }
        Row(
            Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = "Open settings", role = Role.Button, onClick = onAccount)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(profile)
            Column {
                Text(
                    "@${profile?.username.orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(profile?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        val cartCount = profile?.cartListingIds?.size ?: 0
        BarButton(cartOpen, onCart) {
            BadgedBox(badge = { if (cartCount > 0 && !cartOpen) Badge { Text("$cartCount") } }) {
                Icon(Icons.Outlined.ShoppingCart, "Cart, $cartCount items")
            }
        }
        BarButton(notificationsOpen, onNotifications) {
            BadgedBox(badge = { if (unreadNotifications > 0) Badge { Text("$unreadNotifications") } }) {
                Icon(Icons.Outlined.Notifications, "Notifications, $unreadNotifications unread")
            }
        }
    }
}

@Composable
private fun BarButton(active: Boolean, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = if (active) colors.primary else colors.surfaceContainerLowest,
            contentColor = if (active) colors.onPrimary else colors.onSurface,
        ),
        border = BorderStroke(1.dp, if (active) colors.primary else colors.outlineVariant),
        content = icon,
    )
}

@Composable
private fun Avatar(profile: UserProfile?) {
    val modifier = Modifier.size(44.dp).clip(CircleShape)
    if (profile?.avatarUrl.isNullOrBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Text(
                profile?.name?.firstOrNull()?.uppercase().orEmpty(),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    } else {
        AsyncImage(profile.avatarUrl, null, modifier, contentScale = ContentScale.Crop)
    }
}
