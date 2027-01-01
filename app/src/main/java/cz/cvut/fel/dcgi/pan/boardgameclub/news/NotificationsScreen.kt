package cz.cvut.fel.dcgi.pan.boardgameclub.news

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Timestamp
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun NotificationsScreen(
    topBar: @Composable () -> Unit,
    onOpen: (AppNotification) -> Unit,
    vm: NotificationsViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val notifications by vm.notifications.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    NotificationsContent(notifications, snackbar, topBar, onOpen = {
        vm.open(it)
        onOpen(it)
    })
}

@Composable
fun NotificationsContent(
    notifications: Loadable<List<AppNotification>>,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onOpen: (AppNotification) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        LazyColumn(Modifier.padding(pad)) {
            item { ScreenTitle("Notifications") }
            when (notifications) {
                Loadable.Loading -> item { LoadingView(Modifier.padding(32.dp)) }
                is Loadable.Failed -> item { ErrorView(notifications.message) }
                is Loadable.Ready -> {
                    if (notifications.data.isEmpty()) {
                        item {
                            EmptyView(
                                "No notifications yet",
                                "News about your reservations, loans and purchases will appear here",
                                icon = Icons.Outlined.NotificationsNone,
                            )
                        }
                    }
                    items(notifications.data, key = { it.id }) { notification ->
                        NotificationRow(notification, { onOpen(notification) }, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ClubCard(modifier.padding(horizontal = 16.dp, vertical = 4.dp), onClick) {
        ListItem(
            headlineContent = {
                Text(notification.title, fontWeight = if (notification.read) FontWeight.Normal else FontWeight.Bold)
            },
            supportingContent = { Text(notification.body) },
            overlineContent = notification.createdAt?.let { { Text(ago(it)) } },
            trailingContent = if (notification.read) null else ({ UnreadDot() }),
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        )
    }
}

@Composable
private fun UnreadDot() {
    Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
}

private fun ago(time: Timestamp): String =
    DateUtils.getRelativeTimeSpanString(time.toDate().time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
