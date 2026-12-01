package com.woodimension.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.ProductAvailability
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.LocalButtonBorder

/** True when Creative Studio can design this product today. */
val CatalogProduct.isStudioReady: Boolean get() = category in Design.studioCategories

/**
 * A catalogue product: picture, name, short description, starting price, availability and
 * whether it can be designed in Creative Studio. Materials, dimensions and the full price range
 * are on the product page.
 */
@Composable
fun CatalogProductCard(product: CatalogProduct, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    Card(
        onClick = {
            haptics.click()
            onClick()
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalButtonBorder.current,
    ) {
        Box {
            ProductImage(
                category = product.category,
                source = product.image,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.3f),
                showPlaceholderLabel = !product.image.isPhotograph,
            )
            if (product.isStudioReady) {
                Tag(
                    "Studio",
                    icon = Icons.Rounded.Brush,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .semantics { contentDescription = "Can be designed in Creative Studio" },
                )
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                product.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(product.startingPriceLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            AvailabilityTag(product.availability)
        }
    }
}

/** Small coloured label for a product's availability. */
@Composable
fun AvailabilityTag(availability: ProductAvailability, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (availability) {
        ProductAvailability.MadeToOrder -> colors.tertiaryContainer to colors.onTertiaryContainer
        ProductAvailability.Seasonal, ProductAvailability.LimitedEdition -> colors.primaryContainer to colors.onPrimaryContainer
        ProductAvailability.ComingSoon, ProductAvailability.Unavailable, ProductAvailability.SoldOut -> colors.surfaceContainerHighest to colors.onSurfaceVariant
    }
    Tag(availability.label, modifier = modifier, containerColor = container, contentColor = content)
}

@Composable
fun OwnedProductCard(product: RegisteredProduct, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberWoodHaptics()
    Card(
        onClick = {
            haptics.click()
            onClick()
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = LocalButtonBorder.current,
    ) {
        Box {
            ProductImage(
                category = product.category,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.2f),
            )
            if (product.isFavourite) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = "Favourite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(22.dp),
                )
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(product.productName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // The public serial, not the private registration code (cards end up in screenshots).
            Text(
                product.serialLabel,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                product.shelf?.let { Tag(it.label) }
                if (product.isDemo) {
                    Tag(
                        "Demo",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}
