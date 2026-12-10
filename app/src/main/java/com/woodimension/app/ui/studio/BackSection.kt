package com.woodimension.app.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.BackContent
import com.woodimension.app.data.model.BackPictures
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.LogoSide
import com.woodimension.app.data.model.Pricing
import com.woodimension.app.data.model.PriceEstimate
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.designkit.EngravingFiles

/**
 * The back of a keychain: a picture of it (as you'd see it turned over), and the choices for a personalised back.
 * Every keychain gets the Woodimension logo badge on its back; personalising the back costs extra.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackSection(
    design: Design,
    onChange: (Design.() -> Design) -> Unit,
    onBackText: (String) -> Unit,
    onTick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (design.backCustom) "As you'll see it turned over." else "Every keychain has the Woodimension logo on the back. As you'll see it turned over:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BackPreview(design, Modifier.fillMaxWidth())
        val extra = Pricing.keychainCents(design.size, design.shape, bothSides = true) - Pricing.keychainCents(design.size, design.shape)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Personalise the back (+${PriceEstimate.euros(extra)})", style = MaterialTheme.typography.titleSmall)
                Text(
                    "The logo moves to one side, with your text, a picture or your own photo opposite.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = design.backCustom, onCheckedChange = { on -> onTick(); onChange { copy(backCustom = on) } })
        }
        if (!design.backCustom) return@Column

        Text("Logo", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LogoSide.entries.forEach { side ->
                FilterChip(selected = design.backLogoSide == side, onClick = { onTick(); onChange { copy(backLogoSide = side) } }, label = { Text(side.label) })
            }
        }
        Text("Opposite the logo", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackContent.entries.forEach { c ->
                FilterChip(selected = design.backContent == c, onClick = { onTick(); onChange { copy(backContent = c) } }, label = { Text(c.label) })
            }
        }
        when (design.backContent) {
            BackContent.Text -> {
                OutlinedTextField(
                    value = design.backText,
                    onValueChange = onBackText,
                    label = { Text("Text on the back") },
                    singleLine = true,
                    supportingText = { Text("${design.backText.length}/${Design.MAX_TEXT_LENGTH}") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EngravingFont.entries.forEach { font ->
                        FilterChip(
                            selected = design.backFont == font, onClick = { onTick(); onChange { copy(backFont = font) } },
                            label = { Text(font.displayName, fontFamily = font.rememberFontFamily()) },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextSize.entries.forEach { size ->
                        FilterChip(selected = design.backTextSize == size, onClick = { onTick(); onChange { copy(backTextSize = size) } }, label = { Text(size.label) })
                    }
                }
            }
            BackContent.Picture -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BackPictures.all.forEach { picture ->
                    FilterChip(
                        selected = design.backPicture == picture.id,
                        onClick = { onTick(); onChange { copy(backPicture = picture.id) } },
                        label = { Text(picture.label) },
                        leadingIcon = { PictureGlyph(picture.id) },
                    )
                }
            }
            BackContent.Photo -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var cropping by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                val picker = rememberPhotoPicker { name ->
                    onChange { copy(backPhoto = name, backPhotoCrop = com.woodimension.app.data.model.PhotoCrop.Centre) }
                    cropping = true
                }
                if (cropping && design.hasBackPhoto) {
                    PhotoCropDialog(
                        design.backPhoto, backPhotoSpaceAspect(design) ?: 1f, design.backPhotoCrop,
                        onDone = { c -> onChange { copy(backPhotoCrop = c) }; cropping = false },
                        onDismiss = { cropping = false },
                    )
                }
                if (design.backPhoto.isEmpty()) {
                    androidx.compose.material3.OutlinedButton(onClick = { onTick(); picker.pick() }, enabled = !picker.checking, modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add a photo for the back")
                    }
                } else {
                    PhotoChosenRow(design.backPhoto, onChange = { onTick(); picker.pick() }, onRemove = { onTick(); onChange { copy(backPhoto = "") } }, onCrop = { onTick(); cropping = true })
                }
                PhotoPickerStatus(picker)
                PhotoPrivacyNote()
            }
        }
    }
}

/** The back drawn from the very shapes the laser engraves (EngravingFiles.backArt), on the piece's wood. */
@Composable
fun BackPreview(design: Design, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val resolver = LocalFontFamilyResolver.current
    val family = design.backFont.rememberFontFamily()
    val back = remember(design) { backLayout(design) } ?: return
    val art = remember(design, family) { EngravingFiles.backArt(design, measurer, family, resolver).map { it.asComposePath() } }
    val outline = remember(back) { back.outline.asComposePath() }
    val photo = rememberWoodPhoto(design)
    val backPhoto = rememberDesignPhoto(if (design.hasBackPhoto) design.backPhoto else "")
    val engraved = Color(0xFF5A3A22)
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Canvas(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .aspectRatio((back.widthMm / back.heightMm).coerceIn(0.6f, 2.4f))
                .semantics { contentDescription = "The back of the keychain" },
        ) {
            val s = minOf(size.width / back.widthMm, size.height / back.heightMm)
            translate((size.width - back.widthMm * s) / 2f, (size.height - back.heightMm * s) / 2f) {
                scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    if (photo != null) {
                        // The real wood, turned over with the piece (in millimetres, like the rest of the back).
                        clipPath(outline) {
                            withTransform({
                                scale(-1f, 1f, pivot = androidx.compose.ui.geometry.Offset(back.widthMm / 2f, 0f))
                                scale(back.widthMm / photo.width, back.heightMm / photo.height, pivot = androidx.compose.ui.geometry.Offset.Zero)
                            }) {
                                drawImage(
                                    photo,
                                    dstSize = androidx.compose.ui.unit.IntSize(photo.width, photo.height),
                                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                )
                            }
                        }
                    } else {
                        drawPath(outline, WoodBrand.BirchWood)
                    }
                    drawPath(outline, WoodBrand.BirchGrain, style = Stroke(width = 0.4f))
                    back.hole?.let { h -> drawCircle(Color.Black.copy(alpha = 0.55f), h.r, androidx.compose.ui.geometry.Offset(h.cx, h.cy)) }
                    art.forEach { drawPath(it, engraved) }
                }
                // The customer's photo, opposite the logo (drawn at screen resolution, not in millimetres).
                val box = back.content
                if (backPhoto != null && box != null) {
                    drawBurntPhoto(backPhoto, androidx.compose.ui.geometry.Rect(box.left * s, box.top * s, box.right * s, box.bottom * s), engraved, 0.95f, design.backPhotoCrop)
                }
            }
        }
    }
}

/** A small picture chip icon. */
@Composable
private fun PictureGlyph(id: String) {
    val colour = MaterialTheme.colorScheme.onSurface
    val path = remember(id) { pictureShape(id, Rect(0f, 0f, 30f, 30f)).asComposePath() }
    Canvas(Modifier.size(18.dp)) {
        scale(size.width / 24f, size.height / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(path, colour) }
    }
}


