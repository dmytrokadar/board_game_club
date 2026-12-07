package cz.cvut.fel.dcgi.pan.boardgameclub.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun AccountScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onAccountDetails: () -> Unit,
    onNotifications: () -> Unit,
    vm: AccountViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val profile by authVm.profile.collectAsStateWithLifecycle()
    val seeding by vm.seeding.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    AccountContent(
        admin = profile?.admin == true,
        seeding = seeding,
        snackbar = snackbar,
        topBar = topBar,
        onAccountDetails = onAccountDetails,
        onNotifications = onNotifications,
        onSignOut = authVm::signOut,
        onLoadDemoData = vm::loadDemoData,
    )
}

@Composable
fun AccountContent(
    admin: Boolean,
    seeding: Boolean,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onAccountDetails: () -> Unit,
    onNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onLoadDemoData: () -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            ScreenTitle("Settings", if (admin) "You are a club admin." else null)
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsRow("Account Details", "Update your profile info", Icons.Outlined.Person, onAccountDetails)
                SettingsRow("Notifications", "Manage alerts", Icons.Outlined.Notifications, onNotifications)
                SettingsRow("Log out", null, Icons.AutoMirrored.Outlined.Logout, onSignOut)
            }
            if (admin) {
                SectionTitle("Club data")
                OutlinedButton(
                    onLoadDemoData,
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                    enabled = !seeding,
                ) { Text(if (seeding) "Loading..." else "Load demo clubs, games and events") }
            }
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String?, icon: ImageVector, onClick: () -> Unit) {
    ClubCard(Modifier.fillMaxWidth(), onClick = onClick) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = subtitle?.let { { Text(it) } },
            leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewSettings() {
    ClubTheme { AccountContent(false, false, SnackbarHostState(), {}, {}, {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun PreviewSettingsAdmin() {
    ClubTheme { AccountContent(true, false, SnackbarHostState(), {}, {}, {}, {}, {}) }
}
