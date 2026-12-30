package cz.cvut.fel.dcgi.pan.boardgameclub.news

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.Choice
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ChoiceDialog
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.FormButtons
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.FormField
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.PictureField
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import org.koin.androidx.compose.koinViewModel

@Composable
fun NewsEditScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onDone: () -> Unit,
    vm: NewsEditViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val original by vm.original.collectAsStateWithLifecycle()
    val clubs by vm.clubs.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.done.collect { currentOnDone() } }

    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        val item = original
        val loadedClubs = clubs
        val currentForm = form
        when {
            item is Loadable.Failed -> ErrorView(item.message, modifier)
            loadedClubs is Loadable.Failed -> ErrorView(loadedClubs.message, modifier)
            item is Loadable.Ready && item.data == null -> EmptyView("News not found", "It may have been deleted", modifier)
            loadedClubs is Loadable.Ready && currentForm != null ->
                Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
                    SectionTitle(if (vm.isNew) "Add News" else "Edit News")
                    NewsFields(
                        form = currentForm,
                        onTitle = vm::onTitle,
                        onSubtitle = vm::onSubtitle,
                        onDescription = vm::onDescription,
                        onPhoto = vm::onPhoto,
                        onCameraMissing = vm::onCameraMissing,
                    )
                    NewsLocation(loadedClubs.data, currentForm.clubId, vm::onClub)
                    FormButtons(
                        item = "news",
                        deleteWarning = "It will disappear from Home. This cannot be undone.",
                        isNew = vm.isNew,
                        saving = saving,
                        canSave = currentForm.valid && profile?.admin == true,
                        onSave = { profile?.let { vm.save(it.uid) } },
                        onDelete = vm::delete,
                    )
                }
            else -> LoadingView(modifier)
        }
    }
}

@Composable
private fun NewsFields(
    form: NewsForm,
    onTitle: (String) -> Unit,
    onSubtitle: (String) -> Unit,
    onDescription: (String) -> Unit,
    onPhoto: (String?) -> Unit,
    onCameraMissing: () -> Unit,
) {
    val sentences = KeyboardOptions(KeyboardCapitalization.Sentences)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField("Title", form.title, onTitle, "Max $MAX_TITLE symbols", keyboard = sentences.copy(imeAction = ImeAction.Next))
        FormField("Subtitle", form.subtitle, onSubtitle, "Max $MAX_SUBTITLE symbols", keyboard = sentences.copy(imeAction = ImeAction.Next))
        FormField("Description", form.description, onDescription, "Max $MAX_DESCRIPTION symbols", singleLine = false, keyboard = sentences)
        PictureField(form.photo, onPhoto, onCameraMissing)
    }
}

@Composable
private fun NewsLocation(clubs: List<Club>, selectedId: String?, onClub: (String?) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val club = clubs.find { it.id == selectedId }

    ClubListItem(
        title = club?.name ?: "Gaming Club",
        line1 = club?.address ?: "Address",
        line2 = null,
        imageUrl = null,
        modifier = Modifier.padding(top = 4.dp),
        onClick = { choosing = true },
    ) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Select location")
    }
    Text(
        "Select location (optional)",
        Modifier.padding(horizontal = 32.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (choosing) {
        ChoiceDialog(
            "Location",
            listOf(Choice<String?>(null, "No location", null, selected = club == null)) +
                clubs.map { Choice(it.id, it.name, it.address, selected = it.id == selectedId) },
            onChoose = onClub,
            onDismiss = { choosing = false },
        )
    }
}
