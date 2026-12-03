package com.woodimension.app.ui.collection

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.woodimension.app.data.model.AchievementId
import com.woodimension.app.data.model.Achievements
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.designsystem.component.BrandMark
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.woodGrain
import com.woodimension.app.designsystem.theme.LocalAmbientMotion
import com.woodimension.app.designsystem.theme.LocalReducedMotion
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.isPerformanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The badge a passport celebrates: Personal Touch for personalised pieces, otherwise First Creation. */
internal fun RegisteredProduct.associatedAchievement() =
    Achievements.byId(if (isPersonalised) AchievementId.PersonalTouch else AchievementId.FirstCreation)

/**
 * Woodimension Passport: a premium digital certificate for a registered piece, on wood grain in
 * the piece's own wood colours. It shows only shareable facts: the public serial number, never
 * the private registration code. A soft sheen moves across it while the app is in use (not with
 * Reduce motion, in Performance mode, or when idle).
 */
@Composable
internal fun WoodimensionPassportCard(product: RegisteredProduct, dimensions: String, modifier: Modifier = Modifier, gift: Boolean = false) {
    val passport = product.passport
    val (base, grain) = when (product.woodType) {
        WoodType.Birch -> WoodBrand.BirchWood to WoodBrand.BirchGrain
        WoodType.Spruce -> WoodBrand.SpruceWood to WoodBrand.SpruceGrain
    }
    val ink = WoodBrand.DarkWood
    val shape = RoundedCornerShape(36.dp)
    val animate = !LocalReducedMotion.current && !isPerformanceMode && LocalAmbientMotion.current
    val sheen = if (animate) {
        rememberInfiniteTransition(label = "passportSheen").animateFloat(
            initialValue = -0.6f, targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(4_500, easing = LinearEasing), RepeatMode.Restart),
            label = "sheen",
        )
    } else {
        null
    }
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .woodGrain(base, grain.copy(alpha = 0.5f), seed = (product.serialNumber.hashCode() and 0xFFFF) + 3)
            .border(2.dp, ink.copy(alpha = 0.25f), shape)
            .drawWithContent {
                drawContent()
                val s = sheen?.value ?: return@drawWithContent
                val x = size.width * s
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.18f), Color.Transparent),
                        start = Offset(x - size.width * 0.3f, 0f),
                        end = Offset(x + size.width * 0.3f, size.height),
                    ),
                )
            },
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (gift) "A GIFT FOR YOU" else "WOODIMENSION PASSPORT",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold),
                        color = WoodBrand.Terracotta,
                    )
                    Text(passport.passportId, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = ink)
                }
                VerificationChip(passport.isVerified, product.isDemo)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductImage(category = product.category, shape = RoundedCornerShape(24.dp), modifier = Modifier.size(88.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(product.productName, style = MaterialTheme.typography.titleLarge, color = ink, modifier = Modifier.semantics { heading() })
                    Text(passport.edition, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.8f))
                }
            }
            Column(Modifier.fillMaxWidth()) {
                PassportRow("Serial number", passport.serialNumber, ink, mono = true)
                PassportRow("Material", passport.material, ink)
                PassportRow("Dimensions", dimensions, ink)
                PassportRow("Manufactured", passport.manufactured, ink)
                PassportRow("Edition", passport.edition, ink)
                PassportRow("Personalisation", passport.personalisation, ink)
                PassportRow("Made by", passport.maker, ink)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (gift) PassportChip("Made for you by Woodimension", ink) else PassportChip("Badge: ${product.associatedAchievement().title}", ink)
                PassportChip(product.category.shortName, ink)
            }
        }
    }
}

@Composable
private fun VerificationChip(verified: Boolean, demo: Boolean) {
    val (label, icon, color) = when {
        verified -> Triple("Verified", Icons.Rounded.Verified, WoodBrand.ForestGreen)
        demo -> Triple("Demo", Icons.Rounded.WarningAmber, WoodBrand.Terracotta)
        else -> Triple("Not verified", Icons.Rounded.WarningAmber, WoodBrand.Terracotta)
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.5.dp, color, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun PassportRow(label: String, value: String, ink: Color, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.7f), modifier = Modifier.weight(0.42f))
        Text(
            value,
            style = if (mono) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace) else MaterialTheme.typography.bodyMedium,
            color = ink,
            modifier = Modifier.weight(0.58f),
        )
    }
}

@Composable
private fun PassportChip(text: String, ink: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = ink,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, ink.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/**
 * Exports the passport card as a PNG to share. The image is the card exactly as drawn, which
 * never includes the registration code; the file name uses the public serial number.
 */
object PassportImageExporter {
    internal fun fileName(product: RegisteredProduct): String =
        "woodimension-passport-" + (product.serialNumber.ifBlank { "piece-${product.id}" }) + ".png"

    suspend fun export(context: Context, product: RegisteredProduct, image: ImageBitmap): Uri = withContext(Dispatchers.IO) {
        val bitmap = image.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName(product))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun share(context: Context, uri: Uri, product: RegisteredProduct, gift: Boolean = false) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, if (gift) "A gift for you: ${product.productName}" else "Woodimension Passport: ${product.productName}")
            clipData = ClipData.newRawUri(product.productName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share passport image"))
    }
}
