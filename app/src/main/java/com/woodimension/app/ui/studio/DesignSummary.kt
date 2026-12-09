package com.woodimension.app.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.MeasurementUnit
import com.woodimension.app.data.model.Measurements
import com.woodimension.app.data.model.PriceEstimator
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.designsystem.LocalMeasurementUnit
import com.woodimension.app.designsystem.component.InfoRow
import com.woodimension.app.designsystem.component.Tag
import kotlin.math.abs

/** Where the engraving sits, in words: "Centred", "A little left and up". */
internal fun Design.textPositionLabel(): String {
    fun axis(value: Float, negative: String, positive: String): String? = when {
        abs(value) < 0.02f -> null
        value < 0 -> negative
        else -> positive
    }
    val parts = listOfNotNull(axis(textOffsetX, "left", "right"), axis(textOffsetY, "up", "down"))
    return if (parts.isEmpty()) "Centred" else "Moved " + parts.joinToString(" and ")
}

/** The rows of the summary, shared by the card and the exported image's caption. */
internal fun Design.summaryRows(unit: MeasurementUnit = MeasurementUnit.Centimetres): List<Pair<String, String>> = listOf(
    "Product" to category.shortName,
    "Material" to "${wood.displayName} wood",
    "Shape" to shape.displayName,
    // Approximate (ProductSizeGuesses): Woodimension confirms the real size.
    "Dimensions" to "About ${Measurements.size(pieceSize(), unit)} (Woodimension confirms)",
    "Estimated price" to "${PriceEstimator.estimate(this).label} (Woodimension confirms)",
    "Text" to text.ifBlank { "None yet" },
    "Font" to font.displayName,
    "Text size" to textSize.label,
    "Engraving depth" to depth.displayName,
    "Pattern" to pattern.displayName,
    "Text position" to textPositionLabel(),
) + listOfNotNull(
    // The photo itself is never part of a request: the customer sends it by email.
    if (hasPhoto) "Photo" to "Your photo, size ${photoSize.label} (stays on your phone; you email it to Woodimension)" else null,
    if (hasBackPhoto) "Back" to "Your photo opposite the logo (stays on your phone; you email it to Woodimension)" else null,
)

/** The published size if Woodimension has one, otherwise the approximate size of this shape. */
internal fun Design.dimensionsFor(product: CatalogProduct?, unit: MeasurementUnit): String =
    product?.dimensions?.let { Measurements.published(it, unit) }
        ?: "About ${Measurements.size(pieceSize(), unit)} (Woodimension confirms the real size)"

/**
 * Woodimension's own price for the product if it published one; otherwise the app's estimate
 * for this design, inside the catalogue range.
 */
internal fun Design.priceFor(product: CatalogProduct?): String =
    product?.customPriceLabel?.let { "$it (Woodimension confirms the final price)" }
        ?: PriceEstimator.estimate(this).let { "${it.label} (estimate in the ${it.rangeLabel} range; Woodimension confirms the final price)" }

/**
 * Everything chosen for the design, in one card, with its save state and local reference.
 * Says plainly that saving keeps the design on this phone and is not an order.
 */
@Composable
internal fun DesignSummaryCard(design: Design, hasUnsavedChanges: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Design summary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when {
                    !design.isSaved -> Tag("Not saved yet", icon = Icons.Rounded.EditNote)
                    hasUnsavedChanges -> Tag("Unsaved changes", icon = Icons.Rounded.EditNote)
                    else -> Tag(
                        "Saved on this phone",
                        icon = Icons.Rounded.PhoneAndroid,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (design.isComplete) {
                    Tag(
                        "Complete",
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            InfoRow("Reference", design.reference.ifBlank { "Given when you save" })
            design.summaryRows(LocalMeasurementUnit.current).forEach { (label, value) -> InfoRow(label, value) }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Saving keeps this design on your phone. It isn't an order: nothing is sent to Woodimension, " +
                        "and ordering isn't available in the app yet. The reference is for your own records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
