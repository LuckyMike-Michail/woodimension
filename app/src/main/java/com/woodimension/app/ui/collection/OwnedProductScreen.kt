package com.woodimension.app.ui.collection

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.RegisteredProduct
import com.woodimension.app.data.model.Shelf
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.ExpandableCard
import com.woodimension.app.designsystem.component.InfoRow
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Plain (non-observable) holder for the last product shown on screen. */
private class LastShown { var product: RegisteredProduct? = null }

private val dateFormatter: DateTimeFormatter = com.woodimension.app.ui.common.IrishDates.date

@Composable
fun OwnedProductScreen(
    onBack: () -> Unit,
    /** Called once the product has been removed; closes the screen if it's still showing. */
    onRemoved: () -> Unit = onBack,
    onOpenWoodCare: (woodId: String) -> Unit = {},
    onGive: () -> Unit = {},
    viewModel: OwnedProductViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberWoodHaptics()
    // While removing, keep showing the last product as the screen closes instead of
    // flashing "no longer in your collection".
    val lastShown = remember { LastShown() }
    state.product?.let { lastShown.product = it }
    val product = state.product ?: if (state.isRemoving) lastShown.product else null

    val fade = rememberScreenFade()

    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Product details", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                    actions = {
                        if (product != null && !state.isRemoving) {
                            IconButton(onClick = {
                                haptics.toggle(!product.isFavourite)
                                viewModel.toggleFavourite()
                            }) {
                                Icon(
                                    if (product.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (product.isFavourite) "Remove from favourites" else "Add to favourites",
                                )
                            }
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove from collection")
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                WoodLoadingIndicator()
            }
            product == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("This product is no longer in your collection.")
            }
            else -> ProductDetailsContent(
                product = product,
                dimensions = com.woodimension.app.data.model.Measurements.published(state.dimensions, com.woodimension.app.designsystem.LocalMeasurementUnit.current),
                onToggleCare = viewModel::setCareReminder,
                onCareDone = {
                    haptics.confirm()
                    viewModel.markCareDone()
                },
                onOpenWoodCare = onOpenWoodCare,
                onGive = onGive,
                onShelfSelected = {
                    haptics.tick()
                    viewModel.setShelf(it)
                },
                modifier = Modifier.fadingContent(fade).paddingExceptTop(padding),
                topInset = padding.calculateTopPadding(),
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove from collection?") },
            text = { Text("The product will be removed from this device. You can register it again later with its certificate code.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.remove(onRemoved = onRemoved)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProductDetailsContent(
    product: RegisteredProduct,
    dimensions: String,
    onShelfSelected: (Shelf?) -> Unit,
    onToggleCare: (Boolean) -> Unit,
    onCareDone: () -> Unit,
    onOpenWoodCare: (woodId: String) -> Unit,
    onGive: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** Space for the top bar, inside the scroll so content can pass under the bar. */
    topInset: Dp = 0.dp,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberWoodHaptics()
    // The passport is recorded into this layer as it's drawn, so it can be shared as an image.
    val passportLayer = rememberGraphicsLayer()
    var exporting by remember { mutableStateOf(false) }
    var showCode by rememberSaveable { mutableStateOf(false) }
    var giftVersion by rememberSaveable { mutableStateOf(false) }
    var writingTag by rememberSaveable { mutableStateOf(false) }
    val hasNfc = rememberHasNfc()
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // Starts below the bar, but scrolls up under it.
            .padding(top = topInset)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WoodimensionPassportCard(
                product = product,
                dimensions = dimensions,
                gift = giftVersion,
                modifier = Modifier.drawWithContent {
                    passportLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(passportLayer)
                },
            )
            androidx.compose.foundation.layout.Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = giftVersion, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = { giftVersion = it })
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Redeem, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.padding(start = 12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Gift version", style = MaterialTheme.typography.titleSmall)
                    Text("The passport says \"A gift for you\" instead of showing your badge.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(checked = giftVersion, onCheckedChange = null)
            }
            ExpressiveButton(
                text = if (exporting) "Creating image…" else if (giftVersion) "Share gift passport" else "Share passport image",
                icon = Icons.Rounded.Share,
                style = ExpressiveButtonStyle.Tonal,
                enabled = !exporting,
                onClick = {
                    exporting = true
                    scope.launch {
                        try {
                            val uri = PassportImageExporter.export(context, product, passportLayer.toImageBitmap())
                            PassportImageExporter.share(context, uri, product, giftVersion)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppErrorLog.record("Passport export", e)
                        } finally {
                            exporting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            // Writing the passport link to the piece's NFC tag (hidden on phones without NFC).
            if (hasNfc && product.serialNumber.isNotBlank()) {
                ExpressiveButton(
                    text = "Write to NFC tag",
                    icon = Icons.Rounded.Nfc,
                    style = ExpressiveButtonStyle.Outlined,
                    onClick = { haptics.click(); writingTag = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (writingTag) WriteTagDialog(product.serialNumber, onDismiss = { writingTag = false })
            // Giving the piece away (Phase 3). Home & Gifts pieces say so, as they're often bought as presents.
            ExpressiveButton(
                text = "Give this piece to someone",
                icon = Icons.Rounded.Redeem,
                style = ExpressiveButtonStyle.Outlined,
                onClick = { haptics.click(); onGive() },
                modifier = Modifier.fillMaxWidth(),
            )
            if (com.woodimension.app.data.model.ProductCollections.forCategory(product.category)?.id == "home") {
                Text(
                    "Part of the Home & Gifts collection: made to be given.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                "The image shows the public serial number only. Your private registration code is never included.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(product.productName, style = MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag(product.category.shortName)
                Tag(
                    product.woodType.displayName,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Tag(
                    if (product.isDemo) "Demo registration" else "Verified",
                    icon = Icons.Rounded.VerifiedUser,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(20.dp)) {
                    Text("Certificate", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    InfoRow("Serial number", product.serialLabel)
                    // Private: proves ownership once. Hidden until asked, and never on passport images.
                    InfoRow(
                        "Registration code",
                        when {
                            com.woodimension.app.data.backup.BackupFormat.isMissingCode(product.registrationCode) -> "Not in the restored file (exported without codes)"
                            showCode -> product.registrationCode
                            else -> "Hidden (private)"
                        },
                    )
                    TextButton(onClick = {
                        haptics.tick()
                        showCode = !showCode
                    }) { Text(if (showCode) "Hide registration code" else "Show registration code") }
                    InfoRow("Model number", product.modelNumber)
                    InfoRow("Category", product.category.displayName)
                    InfoRow("Wood type", product.woodType.displayName)
                    InfoRow("Manufactured", product.manufacturingDate?.format(dateFormatter) ?: "Not recorded")
                    InfoRow(
                        "Registered",
                        product.registeredAt.atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter),
                    )
                    InfoRow("Personalisation", product.personalisation)
                }
            }

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(20.dp)) {
                    Text("Virtual shelf", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Organise your collection. Placing products on shelves helps unlock the Curator badge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Shelf.entries.forEach { shelf ->
                            val selected = product.shelf == shelf
                            FilterChip(
                                selected = selected,
                                onClick = { onShelfSelected(if (selected) null else shelf) },
                                label = { Text(shelf.label) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }

            ExpandableCard(
                title = "Care instructions",
                subtitle = "Made for this ${product.category.shortName.lowercase()}",
                leading = { MorphingIconBlob(Icons.Rounded.Spa, size = 44.dp) },
            ) {
                product.careInstructions.forEach { line ->
                    Text("•  $line", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
            }

            CareRemindersCard(product, onToggleCare, onCareDone, onOpenWoodCare)

            val passport = product.passport
            ExpandableCard(
                title = "Passport details",
                subtitle = "Finish, repair, end of life and verification",
                initiallyExpanded = false,
                leading = { MorphingIconBlob(Icons.Rounded.VerifiedUser, size = 44.dp) },
            ) {
                InfoRow("Passport ID", passport.passportId)
                InfoRow("Finish", passport.finish)
                InfoRow("Care", passport.careSummary)
                InfoRow("Repair", passport.repair)
                InfoRow("End of life", passport.endOfLife)
                InfoRow("Verification", passport.verification)
            }

            if (product.isDemo) {
                DemoNotice("Demo: this product was registered with a sample code that was only checked on this device. It isn't a secure, verified registration.")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
