package cz.cvut.fel.dcgi.pan.boardgameclub.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ScreenTitle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun AccountDetailsScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    vm: AccountDetailsViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val profile by authVm.profile.collectAsStateWithLifecycle()
    val auth by authVm.authState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    AccountDetailsContent(
        profile = profile,
        email = (auth as? AuthState.SignedIn)?.email.orEmpty(),
        snackbar = snackbar,
        topBar = topBar,
        onSave = { username, name, phone -> profile?.let { vm.save(it.uid, username, name, phone) } },
    )
}

@Composable
fun AccountDetailsContent(
    profile: UserProfile?,
    email: String,
    snackbar: SnackbarHostState,
    topBar: @Composable () -> Unit,
    onSave: (username: String, name: String, phone: String) -> Unit,
) {
    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        if (profile == null) {
            LoadingView(Modifier.padding(pad))
        } else {
            ProfileForm(profile, email, onSave, Modifier.padding(pad))
        }
    }
}

@Composable
private fun ProfileForm(
    profile: UserProfile,
    email: String,
    onSave: (username: String, name: String, phone: String) -> Unit,
    modifier: Modifier,
) {
    val focus = LocalFocusManager.current
    var username by rememberSaveable(profile.uid) { mutableStateOf(profile.username) }
    var name by rememberSaveable(profile.uid) { mutableStateOf(profile.name) }
    var phone by rememberSaveable(profile.uid) { mutableStateOf(profile.phone) }

    val usernameError = usernameError(username)
    val nameError = nameError(name)
    val phoneError = phoneError(phone)
    val valid = usernameError == null && nameError == null && phoneError == null
    val changed = username.trim().removePrefix("@") != profile.username ||
        name.trim() != profile.name ||
        phone.trim() != profile.phone

    Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        ScreenTitle("Account Details", "Update your profile info")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                username, { username = it }, Modifier.fillMaxWidth(),
                label = { Text("Username") }, prefix = { Text("@") }, singleLine = true,
                isError = usernameError != null,
                supportingText = usernameError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                name, { name = it }, Modifier.fillMaxWidth(),
                label = { Text("Name") }, singleLine = true,
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                phone, { phone = it }, Modifier.fillMaxWidth(),
                label = { Text("Phone") }, singleLine = true,
                isError = phoneError != null,
                supportingText = { Text(phoneError ?: "Buyers see it on your listings") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            )
            OutlinedTextField(
                email, {}, Modifier.fillMaxWidth(),
                label = { Text("E-mail") }, singleLine = true, readOnly = true, enabled = false,
            )
            Button(
                onClick = {
                    focus.clearFocus()
                    onSave(username, name, phone)
                },
                enabled = valid && changed,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Save changes") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewAccountDetails() {
    ClubTheme {
        AccountDetailsContent(
            UserProfile(uid = "u1", username = "alex", name = "Alex", phone = "+420 777 123 456"),
            "alex@example.com", SnackbarHostState(), {}, { _, _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewAccountDetailsLoading() {
    ClubTheme { AccountDetailsContent(null, "", SnackbarHostState(), {}, { _, _, _ -> }) }
}
