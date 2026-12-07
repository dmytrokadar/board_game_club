package cz.cvut.fel.dcgi.pan.boardgameclub.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme

fun AuthError.message(): String = when (this) {
    AuthError.WrongCredentials -> "Wrong e-mail or password."
    AuthError.EmailAlreadyUsed -> "This e-mail already has an account. Log in instead."
    AuthError.WeakPassword -> "The password needs at least 6 characters."
    AuthError.InvalidEmail -> "This is not a valid e-mail address."
    AuthError.Offline -> "No connection. Try again when you are online."
    AuthError.Unknown -> "Something went wrong. Try again."
}

@Composable
fun LoginScreen(authVm: AuthViewModel) {
    val state by authVm.login.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onSignIn = authVm::signIn,
        onSignUp = authVm::signUp,
        onForgot = authVm::forgotPassword,
        onSwitchMode = authVm::switchMode,
    )
}

@Composable
fun LoginContent(
    state: LoginState,
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (email: String, password: String, username: String, name: String) -> Unit,
    onForgot: (email: String) -> Unit,
    onSwitchMode: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val create = state.createAccount

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        Icon(Icons.Outlined.Casino, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Text("Board Game Club", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (create) "Create an account to borrow games, reserve tables and sell your games." else "Log in to your club account.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))

        if (create) {
            OutlinedTextField(
                username, { username = it }, Modifier.fillMaxWidth(),
                label = { Text("Username") }, prefix = { Text("@") }, singleLine = true,
            )
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
        }
        OutlinedTextField(
            email, { email = it }, Modifier.fillMaxWidth(),
            label = { Text("E-mail") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            password, { password = it }, Modifier.fillMaxWidth(),
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            supportingText = if (create) ({ Text("At least 6 characters") }) else null,
        )

        state.error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
        state.info?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        val filled = email.isNotBlank() && password.isNotBlank() && (!create || (username.isNotBlank() && name.isNotBlank()))
        Button(
            onClick = { if (create) onSignUp(email, password, username, name) else onSignIn(email, password) },
            enabled = filled && !state.busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            if (state.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(if (create) "Create account" else "Log in")
        }
        TextButton(onSwitchMode) { Text(if (create) "I already have an account" else "New here? Create an account") }
        if (!create) {
            TextButton({ onForgot(email) }, enabled = email.isNotBlank()) { Text("Forgot password") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreviewLogin() {
    ClubTheme { LoginContent(LoginState(error = AuthError.WrongCredentials), { _, _ -> }, { _, _, _, _ -> }, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun PreviewCreateAccount() {
    ClubTheme { LoginContent(LoginState(createAccount = true), { _, _ -> }, { _, _, _, _ -> }, {}, {}) }
}
