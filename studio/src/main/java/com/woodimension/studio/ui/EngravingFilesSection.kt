package com.woodimension.studio.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShapeLine
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.ui.studio.EngravingFonts
import com.woodimension.designkit.EngravingArt
import com.woodimension.designkit.EngravingFiles
import com.woodimension.studio.BuildConfig
import com.woodimension.studio.data.HandoverFormat
import com.woodimension.studio.data.StudioOrder
import com.woodimension.studio.ui.theme.StudioFont
import com.woodimension.studio.ui.theme.rememberStudioFontFamily
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.util.Locale

/**
 * The approved design as files for the engraving: an SVG for LightBurn (red cut line, black engraving, text already
 * shapes, real size in mm) and a PDF job sheet. Made from the same geometry as the customer's preview.
 */
@Composable
fun EngravingFilesSection(order: StudioOrder, design: Design, piece: Int = 0) {
    val context = LocalContext.current
    val measurer = rememberTextMeasurer()
    val resolver = LocalFontFamilyResolver.current
    // The bundled engraving fonts: the very ones the customer's preview used.
    val art = remember(design) {
        runCatching {
            EngravingFiles.art(
                design, measurer, EngravingFonts.family(design.font, context.assets), resolver,
                backFontFamily = EngravingFonts.family(design.backFont, context.assets),
            )
        }.getOrNull()
    }
    var problem by remember { mutableStateOf<String?>(null) }
    // A basket's later pieces get their number in the file names, so they don't overwrite each other.
    val base = if (piece == 0) order.reference else "${order.reference} piece ${piece + 1}"
    val saveSvg = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri != null && art != null) problem = write(context, uri) { svgBytes(art, order, design).let(it::write) }
    }
    val saveBackSvg = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri != null && art != null) problem = write(context, uri) { backSvgBytes(art, order, design)?.let(it::write) }
    }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null && art != null) problem = write(context, uri) { EngravingFiles.jobSheetPdf(art, jobInfo(order, design), it) }
    }

    if (art == null) {
        Text("This design couldn't be turned into engraving files.", color = MaterialTheme.colorScheme.error)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Real size ${mm(art.widthMm)} × ${mm(art.heightMm)} mm. Red is the cut line, black is engraved. " +
                "The SVG opens in LightBurn with the two colours as separate layers; the text is already shapes, so no font is needed." +
                if (art.back.isNotEmpty()) " The back is its own file: flip the piece over left to right in the same place and engrave it. " +
                    "Its green outline is only a guide (the piece turned over); don't cut it." else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ArtPreview(art)
        val hasBack = art.back.isNotEmpty()
        FileRow(
            icon = Icons.Rounded.ShapeLine, label = if (hasBack) "Front laser file (SVG)" else "Laser file (SVG)",
            onShare = { problem = share(context, if (hasBack) "$base front.svg" else "$base.svg", "image/svg+xml") { svgBytes(art, order, design).let(it::write) } },
            onSave = { saveSvg.launch(if (hasBack) "$base front.svg" else "$base.svg") },
        )
        if (hasBack) {
            FileRow(
                icon = Icons.Rounded.ShapeLine, label = "Back laser file (SVG)",
                onShare = { problem = share(context, "$base back.svg", "image/svg+xml") { backSvgBytes(art, order, design)?.let(it::write) } },
                onSave = { saveBackSvg.launch("$base back.svg") },
            )
        }
        FileRow(
            icon = Icons.Rounded.Description, label = "Job sheet (PDF)",
            onShare = { problem = share(context, "$base job sheet.pdf", "application/pdf") { EngravingFiles.jobSheetPdf(art, jobInfo(order, design), it) } },
            onSave = { savePdf.launch("$base job sheet.pdf") },
        )
        problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun FileRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onShare: () -> Unit, onSave: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp)); Text("Share")
            }
            OutlinedButton(onClick = onSave) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.padding(end = 6.dp)); Text("Save to phone")
            }
        }
    }
}

/** The art as the laser sees it: white board, black engraving, red cut line. */
@Composable
private fun ArtPreview(art: EngravingArt) {
    val engrave = remember(art) { art.engrave.map { it.asComposePath() } }
    val cut = remember(art) { art.cut.map { it.asComposePath() } }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(16.dp),
    ) {
        val scale = minOf(size.width / art.widthMm, size.height / art.heightMm)
        withTransform({
            translate((size.width - art.widthMm * scale) / 2f, (size.height - art.heightMm * scale) / 2f)
            scale(scale, scale, androidx.compose.ui.geometry.Offset.Zero)
        }) {
            engrave.forEach { drawPath(it, Color.Black) }
            cut.forEach { drawPath(it, Color.Red, style = Stroke(width = 1.5f / scale)) }
        }
    }
}

private fun backSvgBytes(art: EngravingArt, order: StudioOrder, design: Design): ByteArray? =
    EngravingFiles.backSvg(art, "${order.reference}: ${design.name} (back)")?.toByteArray(Charsets.UTF_8)

private fun svgBytes(art: EngravingArt, order: StudioOrder, design: Design): ByteArray =
    EngravingFiles.svg(art, "${order.reference}: ${design.name}").toByteArray(Charsets.UTF_8)

private fun jobInfo(order: StudioOrder, design: Design): EngravingFiles.JobInfo {
    val size = design.pieceSize()
    return EngravingFiles.JobInfo(
        reference = order.reference,
        title = order.displayTitle,
        details = listOfNotNull(
            "Engraving text" to design.text.ifBlank { "None" },
            "Shape" to design.shape.displayName,
            "Wood" to design.wood.displayName,
            "Size" to if (design.category == com.woodimension.app.data.model.ProductCategory.Keychain) {
                "${design.size.label}: ${mm(size.widthMm)} × ${mm(size.heightMm)} × ${mm(size.thicknessMm)} mm"
            } else {
                "${mm(size.widthMm)} × ${mm(size.heightMm)} × ${mm(size.thicknessMm)} mm (approximate)"
            },
            "Font" to "${design.font.displayName}, size ${design.textSize.label}",
            "Engraving depth" to design.depth.displayName,
            "Pattern" to design.pattern.displayName,
            if (design.hasPhoto) "Photo" to "The customer's photo, size ${design.photoSize.label} (emailed by the customer; check it, then place it in the green box)" else null,
            if (design.category == com.woodimension.app.data.model.ProductCategory.Keychain) {
                "Back (back file)" to if (!design.backCustom) "Logo badge, top right" else when (design.backContent) {
                    com.woodimension.app.data.model.BackContent.Text -> "Logo ${design.backLogoSide.label.lowercase()}, text \"${design.backText.ifBlank { "none" }}\" (${design.backFont.displayName}, size ${design.backTextSize.label})"
                    com.woodimension.app.data.model.BackContent.Picture -> "Logo ${design.backLogoSide.label.lowercase()}, picture: ${com.woodimension.app.data.model.BackPictures.byId(design.backPicture).label}"
                    com.woodimension.app.data.model.BackContent.Photo -> "Logo ${design.backLogoSide.label.lowercase()}, the customer's photo opposite (emailed by the customer; green box in the back file)"
                }
            } else null,
            "Customer" to "Guest ····${order.customerTag}",
            order.createdAt?.let { "Received" to HandoverFormat.time(it) },
            order.estimatedCollection?.let { "Ready by" to it },
        ),
        instructions = order.instructions,
        footer = "Woodimension Studio ${BuildConfig.VERSION_NAME} · made ${HandoverFormat.time(Instant.now())} · red: cut, black: engrave" + if (design.category == com.woodimension.app.data.model.ProductCategory.Keychain) " · back: its own file (flip the piece left to right, then engrave)" else "",
    )
}

private fun mm(v: Float): String = if (v >= 100f) String.format(Locale.ROOT, "%.0f", v) else String.format(Locale.ROOT, "%.1f", v)

/** Writes a file the user chose to save. Returns a problem to show, or null. */
private fun write(context: Context, uri: Uri, body: (OutputStream) -> Unit): String? = runCatching {
    context.contentResolver.openOutputStream(uri)?.use(body) ?: error("no stream")
    null
}.getOrElse { "Couldn't save the file. Please try again." }

/** Writes the file to Studio's cache and opens the share sheet (Quick Share, Drive, email...). */
private fun share(context: Context, name: String, mime: String, body: (OutputStream) -> Unit): String? = runCatching {
    val dir = File(context.cacheDir, "engraving").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() } // only the file being shared is kept
    val file = File(dir, name)
    file.outputStream().use(body)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Share $name").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    null
}.getOrElse { "Couldn't share the file. Please try again." }
