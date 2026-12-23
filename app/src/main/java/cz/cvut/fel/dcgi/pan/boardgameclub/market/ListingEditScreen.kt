package cz.cvut.fel.dcgi.pan.boardgameclub.market

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.games.ALL_GENRES
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GENRES
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GenreChips
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.Choice
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ChoiceDialog
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubCard
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubListItem
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ErrorView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.Loadable
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.SectionTitle
import java.io.File
import org.koin.androidx.compose.koinViewModel

private val Green = Color(0xFF166534)

@Composable
fun ListingEditScreen(
    authVm: AuthViewModel,
    topBar: @Composable () -> Unit,
    onDone: () -> Unit,
    onDeleted: () -> Unit,
    vm: ListingEditViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    val original by vm.original.collectAsStateWithLifecycle()
    val clubs by vm.clubs.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val profile by authVm.profile.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    val currentOnDeleted by rememberUpdatedState(onDeleted)

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(Unit) { vm.done.collect { currentOnDone() } }
    LaunchedEffect(Unit) { vm.deleted.collect { currentOnDeleted() } }

    Scaffold(topBar = topBar, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        val modifier = Modifier.padding(pad)
        val listing = original
        val loadedClubs = clubs
        val currentForm = form
        when {
            listing is Loadable.Failed -> ErrorView(listing.message, modifier)
            loadedClubs is Loadable.Failed -> ErrorView(loadedClubs.message, modifier)
            listing is Loadable.Ready && listing.data == null ->
                EmptyView("Product not found", "It may have been deleted", modifier)
            loadedClubs is Loadable.Ready && currentForm != null ->
                Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
                    SectionTitle(if (vm.isNew) "Add New Product" else "Edit product page")
                    ListingFields(
                        form = currentForm,
                        onTitle = vm::onTitle,
                        onDescription = vm::onDescription,
                        onPrice = vm::onPrice,
                        onPhoto = vm::onPhoto,
                        onCameraMissing = vm::onCameraMissing,
                    )
                    SectionTitle("Genre")
                    GenreChips(currentForm.genre, vm::onGenre, GENRES - ALL_GENRES)
                    SectionTitle("Locations for Meetup")
                    MeetupClubs(loadedClubs.data, currentForm.clubIds, vm::addClub, vm::removeClub)
                    ListingButtons(
                        isNew = vm.isNew,
                        saving = saving,
                        canSave = currentForm.valid && profile != null,
                        onSave = { profile?.let { vm.save(it.uid) } },
                        onDelete = vm::delete,
                    )
                }
            else -> LoadingView(modifier)
        }
    }
}

@Composable
private fun ListingFields(
    form: ListingForm,
    onTitle: (String) -> Unit,
    onDescription: (String) -> Unit,
    onPrice: (String) -> Unit,
    onPhoto: (String?) -> Unit,
    onCameraMissing: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField(
            "Product Name", form.title, onTitle, "Max $MAX_TITLE symbols",
            keyboard = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
        FormField(
            "Description", form.description, onDescription, "Max $MAX_DESCRIPTION symbols",
            singleLine = false,
            keyboard = KeyboardOptions(KeyboardCapitalization.Sentences),
        )
        FormField(
            "Price", form.price, onPrice, "Only numbers",
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            trailing = if (form.priceValid) ({ Icon(Icons.Outlined.Check, null, tint = Green) }) else null,
        )
        PictureField(form.photo, onPhoto, onCameraMissing)
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    trailing: @Composable (() -> Unit)? = null,
) {
    TextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = { Text(hint) },
        trailingIcon = trailing,
        singleLine = singleLine,
        keyboardOptions = keyboard,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun PictureField(photo: String?, onPhoto: (String?) -> Unit, onCameraMissing: () -> Unit) {
    val context = LocalContext.current
    var cameraPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(TakePicture()) { taken -> if (taken) cameraPhoto?.let(onPhoto) }
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let { onPhoto(it.toString()) } }

    ClubCard(Modifier.fillMaxWidth()) {
        Column {
            if (photo != null) {
                AsyncImage(
                    photo,
                    "Product picture",
                    Modifier.fillMaxWidth().height(200.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Picture", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (photo != null) {
                    IconButton({ onPhoto(null) }) {
                        Icon(Icons.Outlined.Delete, "Remove picture", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton({
                    val uri = newPhotoUri(context)
                    cameraPhoto = uri.toString()
                    try {
                        camera.launch(uri)
                    } catch (_: ActivityNotFoundException) {
                        onCameraMissing()
                    }
                }) { Icon(Icons.Outlined.PhotoCamera, "Take a photo", tint = Green) }
                IconButton({ gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Outlined.FileUpload, "Choose from gallery", tint = Green)
                }
            }
        }
    }
}

private fun newPhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File.createTempFile("photo", ".jpg", folder)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
private fun MeetupClubs(clubs: List<Club>, selected: List<String>, onAdd: (String) -> Unit, onRemove: (String) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val (chosen, others) = clubs.partition { it.id in selected }

    chosen.forEach { club ->
        ClubListItem(club.name, club.address, null, null) {
            IconButton({ onRemove(club.id) }) {
                Icon(Icons.Outlined.Delete, "Remove ${club.name}", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (others.isNotEmpty()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton({ choosing = true }) {
                Text("Add new location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Icon(Icons.Outlined.AddCircleOutline, null, Modifier.padding(start = 8.dp))
            }
        }
    }
    if (choosing) {
        ChoiceDialog(
            "Meetup location",
            others.map { Choice(it.id, it.name, it.address, selected = false) },
            onChoose = onAdd,
            onDismiss = { choosing = false },
        )
    }
}

@Composable
private fun ListingButtons(isNew: Boolean, saving: Boolean, canSave: Boolean, onSave: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onSave, Modifier.fillMaxWidth().height(48.dp), enabled = canSave && !saving) {
            Text(if (saving) "Saving..." else if (isNew) "Add product" else "Save changes")
        }
        if (!isNew) {
            TextButton({ confirmDelete = true }, enabled = !saving) { Text("Delete product") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete product?") },
            text = { Text("It will disappear from the market. This cannot be undone.") },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep") } },
        )
    }
}
