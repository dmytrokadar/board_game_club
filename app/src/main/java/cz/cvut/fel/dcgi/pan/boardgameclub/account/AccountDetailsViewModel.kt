package cz.cvut.fel.dcgi.pan.boardgameclub.account

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

private val USERNAME = Regex("[A-Za-z0-9._]{3,20}")
private val PHONE = Regex("\\+?[0-9 ]{9,16}")

fun usernameError(value: String): String? =
    if (USERNAME.matches(value.trim().removePrefix("@"))) null else "Use 3-20 letters, numbers, dots or underscores"

fun nameError(value: String): String? =
    if (value.isNotBlank()) null else "Enter your name"

fun phoneError(value: String): String? =
    if (value.isBlank() || PHONE.matches(value.trim())) null else "Invalid phone number"

class AccountDetailsViewModel(private val users: UserRepository) : ViewModel() {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun save(uid: String, username: String, name: String, phone: String) {
        users.updateProfile(uid, username.trim().removePrefix("@"), name.trim(), phone.trim()) {
            _messages.tryEmit("Could not save your profile. Try again")
        }
        _messages.tryEmit("Your profile is saved")
    }
}
