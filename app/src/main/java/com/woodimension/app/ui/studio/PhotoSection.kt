package com.woodimension.app.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.PhotoSize
import com.woodimension.app.data.photos.DesignPhotos
import com.woodimension.app.data.photos.PhotoCheck
import com.woodimension.app.designsystem.component.ShapeShuffleIndicator
import kotlinx.coroutines.launch

/** The customer's photo [photo] for drawing (loaded from this phone), or null while loading or without one. */
@Composable
fun rememberDesignPhoto(photo: String): ImageBitmap? {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(null, photo) { value = DesignPhotos.load(context, photo) }.value
}

/** Picking a photo: it is read, checked on this phone, and only kept if it passes. */
class PhotoPickerState {
    var checking by mutableStateOf(false)
    var problem by mutableStateOf<String?>(null)
    internal var launch: () -> Unit = {}
    fun pick() = launch()
}

@Composable
fun rememberPhotoPicker(onPicked: (String) -> Unit): PhotoPickerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { PhotoPickerState() }
    // The system photo picker: the app sees only the one photo chosen, and needs no permission.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        state.problem = null
        state.checking = true
        scope.launch {
            val bitmap = DesignPhotos.decode(context, uri)
            val result = if (bitmap == null) null else PhotoCheck.check(context, bitmap)
            when {
                bitmap == null -> state.problem = "That photo couldn't be opened. Try another one."
                result is PhotoCheck.Result.Blocked -> state.problem = result.reason
                result is PhotoCheck.Result.Failed -> state.problem = "The photo couldn't be checked, so it can't be used. Try again, or try another photo."
                else -> DesignPhotos.save(context, bitmap)?.let(onPicked) ?: run { state.problem = "The photo couldn't be kept on this phone. Is it full?" }
            }
            state.checking = false
        }
    }
    state.launch = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    return state
}

/** What a photo picker is doing: checking, or why the last photo couldn't be used. */
@Composable
fun PhotoPickerStatus(state: PhotoPickerState) {
    if (state.checking) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            ShapeShuffleIndicator(active = true)
            Spacer(Modifier.width(12.dp))
            Text("Checking the photo on this phone…", style = MaterialTheme.typography.bodyMedium)
        }
    }
    state.problem?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
}

/** The promise, shown wherever a photo can be added. */
@Composable
fun PhotoPrivacyNote() {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            "Your photo stays on this phone: Woodimension doesn't collect it. It's checked here, on the phone, for " +
                "inappropriate content. If you request this design, you send the photo to Woodimension yourself by " +
                "email, and Woodimension checks it again before engraving. Family, friends, pets, places and landmarks are " +
                "all welcome; nudity, violence and hate are not.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A small picture of the chosen photo, with Change and Remove. */
@Composable
fun PhotoChosenRow(photo: String, onChange: () -> Unit, onRemove: () -> Unit) {
    val image = rememberDesignPhoto(photo)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (image != null) {
            Image(image, contentDescription = "Your photo", contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
        } else {
            Text("Photo missing on this phone: add it again.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
        }
        TextButton(onClick = onChange) { Text("Change") }
        TextButton(onClick = onRemove) {
            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Remove")
        }
    }
}

/** Creative Studio's "Your photo" section, for the front. */
@Composable
fun PhotoSection(design: Design, onChange: (Design.() -> Design) -> Unit, onTick: () -> Unit) {
    val picker = rememberPhotoPicker { name -> onChange { copy(photo = name) } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (design.photo.isEmpty()) {
            OutlinedButton(onClick = { onTick(); picker.pick() }, enabled = !picker.checking, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add a photo")
            }
        } else {
            PhotoChosenRow(design.photo, onChange = { onTick(); picker.pick() }, onRemove = { onTick(); onChange { copy(photo = "") } })
            Text("Photo size", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                PhotoSize.entries.forEachIndexed { index, size ->
                    SegmentedButton(
                        selected = design.photoSize == size,
                        onClick = { onTick(); onChange { copy(photoSize = size) } },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = PhotoSize.entries.size),
                    ) { Text(size.label) }
                }
            }
            Text(
                "Engraved in shades of brown, like a sepia photo. Drag or nudge the text to sit beside it, or leave the text empty.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PhotoPickerStatus(picker)
        PhotoPrivacyNote()
    }
}

/** Deletes photos that no saved design or draft uses any more (run when Creative Studio opens). */
@Composable
fun CleanUpUnusedPhotos(inUse: suspend () -> Set<String>) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { DesignPhotos.cleanUp(context, inUse()) }
}
