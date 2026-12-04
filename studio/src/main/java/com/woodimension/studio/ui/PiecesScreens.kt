package com.woodimension.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.GiftState
import com.woodimension.studio.data.HandoverFormat
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.PieceOwner
import com.woodimension.studio.data.PiecesRepository
import com.woodimension.studio.data.SerialSearch
import com.woodimension.studio.data.StudioGift
import com.woodimension.studio.data.StudioPiece
import com.woodimension.studio.ui.components.ListCard
import com.woodimension.studio.ui.components.SectionTitle
import kotlinx.coroutines.launch

enum class CodesTab(val label: String) { Make("Make codes"), Find("Find a piece"), Gifts("Gifts") }

@Composable
fun CodesTabs(selected: CodesTab, onSelect: (CodesTab) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CodesTab.entries.forEach { t -> FilterChip(selected = t == selected, onClick = { onSelect(t) }, label = { Text(t.label) }) }
    }
}

/** Find a piece by its public serial, or pick one of the latest codes. Shows everything Woodimension knows about it. */
@Composable
fun FindPieceTab(cloud: StudioCloud) {
    if (!cloud.isAvailable) { Text("No backend is set up in this build."); return }
    val repository = remember(cloud) { PiecesRepository(cloud) }
    val recent by remember(repository) { repository.recent() }.collectAsState(initial = Loadable.Loading)
    val scope = rememberCoroutineScope()
    var typed by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<Loadable<List<StudioPiece>>?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    fun look(serial: String) {
        focus.clearFocus()
        val clean = SerialSearch.normalise(serial)
        if (clean == null) { problem = "Serials look like WDS-2026-BK-00001."; return }
        problem = null
        searched = clean
        typed = clean
        result = Loadable.Loading
        scope.launch { result = repository.bySerial(clean) }
    }

    Text("Type the serial number from a piece's passport or NFC tag (the public one, never the private code).", style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = typed, onValueChange = { typed = it.take(24); problem = null },
        label = { Text("Serial number") }, placeholder = { Text("WDS-2026-BK-00001") }, singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { look(typed) }),
        trailingIcon = { IconButton(onClick = { look(typed) }) { Icon(Icons.Rounded.Search, contentDescription = "Find") } },
        isError = problem != null, supportingText = problem?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )
    when (val r = result) {
        null -> Unit
        Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Looking up the serial" })
        is Loadable.Failed -> Text(r.message, color = MaterialTheme.colorScheme.error)
        is Loadable.Loaded -> if (r.value.isEmpty()) {
            Text("No code has the serial $searched.", style = MaterialTheme.typography.bodyMedium)
        } else {
            r.value.forEachIndexed { i, piece -> PieceCard(piece, current = i == 0) }
            if (r.value.size > 1) Text("This piece has changed hands: older records are its earlier owners' retired codes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PassportTagSection(initialSerial = r.value.first().serial)
        }
    }

    SectionTitle("Latest codes")
    when (val l = recent) {
        Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Loading the latest codes" })
        is Loadable.Failed -> Text(l.message, color = MaterialTheme.colorScheme.error)
        is Loadable.Loaded -> if (l.value.isEmpty()) Text("No codes yet. Make some in Make codes.", style = MaterialTheme.typography.bodyMedium)
        else l.value.forEachIndexed { i, p ->
            ListCard(Icons.Rounded.Inventory2, seed = i, onClick = { look(p.serial) }) {
                Column(Modifier.padding(14.dp)) {
                    Text(p.serial, style = MaterialTheme.typography.titleSmall)
                    Text("${p.title} · ${ownerWords(p.owner)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun PieceCard(piece: StudioPiece, current: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (current) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(piece.title, style = MaterialTheme.typography.titleMedium)
            Text(piece.serial, style = MaterialTheme.typography.bodyMedium)
            Line("Product type", piece.categoryId.replace('_', ' ').replaceFirstChar(Char::uppercase))
            piece.woodId?.let { Line("Wood", it.replaceFirstChar(Char::uppercase)) }
            piece.madeAt?.let { Line("Code made", HandoverFormat.time(it)) }
            piece.batch?.let { Line("Batch", it) }
            Line("Status", ownerWords(piece.owner))
            if (piece.giftedFrom != null) Line("History", "Received as a gift")
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}

private fun ownerWords(owner: PieceOwner): String = when (owner) {
    PieceOwner.NotRegistered -> "Not registered yet"
    is PieceOwner.Registered -> "Registered by guest ····${owner.guestTag}" + (owner.at?.let { " on ${HandoverFormat.time(it)}" } ?: "")
    is PieceOwner.Gifted -> "Given away" + (owner.at?.let { " on ${HandoverFormat.time(it)}" } ?: "") + " (this code is retired)"
}

/** Every gift code, with its state, the piece it's for and its dates. */
@Composable
fun GiftsTab(cloud: StudioCloud) {
    if (!cloud.isAvailable) { Text("No backend is set up in this build."); return }
    val repository = remember(cloud) { PiecesRepository(cloud) }
    val gifts by remember(repository) { repository.gifts() }.collectAsState(initial = Loadable.Loading)
    var filter by remember { mutableStateOf<GiftState?>(null) }
    Text("Gift codes customers made to give a piece to someone. Only guest tags are shown, never anyone's name.", style = MaterialTheme.typography.bodyMedium)
    when (val g = gifts) {
        Loadable.Loading -> CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Loading gifts" })
        is Loadable.Failed -> Text(g.message, color = MaterialTheme.colorScheme.error)
        is Loadable.Loaded -> {
            val all = g.value
            // The chips wrap onto a new line when they don't fit, instead of squeezing the last one.
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All (${all.size})") })
                GiftState.entries.forEach { s ->
                    val n = all.count { it.state == s }
                    FilterChip(selected = filter == s, onClick = { filter = if (filter == s) null else s }, label = { Text("${s.label} ($n)") })
                }
            }
            val shown = all.filter { filter == null || it.state == filter }
            if (shown.isEmpty()) Text(if (all.isEmpty()) "No gifts yet." else "None here.", style = MaterialTheme.typography.bodyMedium)
            shown.forEachIndexed { i, gift -> GiftCard(gift, i) }
        }
    }
}

@Composable
private fun GiftCard(gift: StudioGift, seed: Int) {
    ListCard(Icons.Rounded.CardGiftcard, seed = seed) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(gift.code, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                AssistChip(onClick = {}, label = { Text(gift.state.label) })
            }
            Text(gift.piece?.let { "${it.title} · ${it.serial}" } ?: "Piece not found", style = MaterialTheme.typography.bodyMedium)
            Text(
                "From guest ····${gift.fromTag}" + (gift.toTag?.let { " to guest ····$it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                listOfNotNull(
                    gift.createdAt?.let { "Made ${HandoverFormat.time(it)}" },
                    when (gift.state) {
                        GiftState.Received -> gift.acceptedAt?.let { "received ${HandoverFormat.time(it)}" }
                        GiftState.Waiting -> gift.expiresAt?.let { "ends ${HandoverFormat.time(it)}" }
                        GiftState.Expired -> gift.expiresAt?.let { "ended ${HandoverFormat.time(it)}" }
                        GiftState.Cancelled -> null
                    },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
