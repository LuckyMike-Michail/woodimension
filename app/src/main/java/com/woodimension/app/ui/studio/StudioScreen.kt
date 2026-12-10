package com.woodimension.app.ui.studio

import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.layout.positionInWindow

import androidx.compose.ui.layout.onGloballyPositioned

import com.woodimension.app.ui.sideBarPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.DesignShape
import com.woodimension.app.data.model.Measurements
import com.woodimension.app.data.model.pieceSize
import com.woodimension.app.data.model.EngravingDepth
import com.woodimension.app.data.model.EngravingFont
import com.woodimension.app.data.model.TextSize
import com.woodimension.app.data.model.WoodType
import com.woodimension.app.data.model.takesPhoto
import com.woodimension.app.designsystem.component.DemoNotice
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodSwatch
import com.woodimension.app.designsystem.component.rememberRevealOnScrollState
import com.woodimension.app.designsystem.component.revealItem
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.designsystem.theme.WoodBrand
import com.woodimension.app.designsystem.theme.rememberBrandFontFamily
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.common.DeleteDesignDialog
import com.woodimension.app.ui.common.DesignMenu
import com.woodimension.app.ui.common.RenameDesignDialog
import com.woodimension.app.data.diagnostics.AppErrorLog
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.CancellationException
import com.woodimension.app.ui.tabScreenInsets
import com.woodimension.app.ui.TabTitle
import com.woodimension.app.ui.navigation.TopLevelDestination
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val NUDGE = 0.04f

@Composable
fun StudioScreen(
    onOpenReview: (designId: Long) -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onCompare: () -> Unit = {},
    onSeeInRoom: () -> Unit = {},
    onOpenIdeas: (com.woodimension.app.data.model.ProductCategory) -> Unit = {},
    viewModel: StudioViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val currentOnOpenReview by rememberUpdatedState(onOpenReview)
    // Read through the latest value, so the title bar buttons don't change on every recomposition.
    val currentOnOpenOrders by rememberUpdatedState(onOpenOrders)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val savedDesigns by viewModel.savedDesigns.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val haptics = rememberWoodHaptics()
    val currentHaptics by rememberUpdatedState(haptics)
    val currentHasUnsavedChanges by rememberUpdatedState(state.hasUnsavedChanges)
    var showDesigns by rememberSaveable { mutableStateOf(false) }
    // An action (new design / open another) waiting for the user to confirm discarding changes.
    var pendingDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    var designToDelete by remember { mutableStateOf<Design?>(null) }
    var designToRename by remember { mutableStateOf<Design?>(null) }
    var showCloseUp by rememberSaveable { mutableStateOf(false) }
    var showRealSize by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // The live preview is recorded into this layer as it's drawn, so "Export image" can turn
    // exactly what's on screen into a PNG.
    val previewLayer = rememberGraphicsLayer()
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    var exporting by remember { mutableStateOf(false) }
    // Gift version: exports leave out the reference and technical details (Phase 3).
    var giftVersion by rememberSaveable { mutableStateOf(false) }
    val currentGiftVersion by rememberUpdatedState(giftVersion)
    val arMeasurer = rememberTextMeasurer()
    val arDensity = LocalDensity.current
    // AR 1: flat pieces, on phones with Google Play Services for AR (or that can get it).
    val arReady = remember(context) { com.woodimension.app.ui.ar.arSupport(context) != com.woodimension.app.ui.ar.ArSupport.Unsupported }
    val seeInRoom: (() -> Unit)? = if (arReady && state.design.category in com.woodimension.app.ui.ar.ArPieces.flatCategories) {
        {
            val design = state.design
            scope.launch {
                try {
                    val image = renderPieceImage(design, AR_IMAGE_PX, arMeasurer, EngravingFonts.family(design.font, context.assets), arDensity, WoodPhotos.load(context, design), userPhoto = if (design.hasPhoto) com.woodimension.app.data.photos.DesignPhotos.load(context, design.photo) else null)
                    com.woodimension.app.ui.ar.ArPieces.pending = com.woodimension.app.ui.ar.ArPieces.make(design, image)
                    onSeeInRoom()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppErrorLog.record("See it in your room", e)
                    snackbar.showSnackbar("Couldn't prepare the design. Please try again.")
                }
            }
        }
    } else null
    val exportImage: () -> Unit = {
        if (!exporting) {
            exporting = true
            val design = state.design
            scope.launch {
                try {
                    val bitmap = previewLayer.toImageBitmap()
                    val uri = DesignImageExporter.export(context, design, bitmap, surfaceColor.toArgb(), onSurfaceColor.toArgb(), giftVersion)
                    DesignImageExporter.share(context, uri, design, giftVersion)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppErrorLog.record("Studio image export", e)
                    snackbar.showSnackbar("Couldn't create the image. Please try again.")
                } finally {
                    exporting = false
                }
            }
        }
    }
    // Remembered, so it (and the title bar buttons that use it) stay the same object while the
    // design changes, e.g. on every frame of dragging text. It still reads the latest state.
    val runOrConfirm: (() -> Unit) -> Unit = remember {
        { action -> if (currentHasUnsavedChanges) pendingDiscard = action else action() }
    }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is StudioEvent.Saved -> {
                    currentHaptics.confirm()
                    launch { snackbar.showSnackbar(event.message) }
                }
                is StudioEvent.Export -> DesignSpecExporter.share(context, event.design, currentGiftVersion)
                StudioEvent.DraftRestored -> launch { snackbar.showSnackbar("Picked up your unsaved design where you left off") }
                is StudioEvent.OpenReview -> currentOnOpenReview(event.designId)
            }
        }
    }

    // Title, current design and Studio's own buttons, in the shared tab title bar. The buttons
    // exist only on this tab, so they fade in and out with the title.
    // The buttons are remembered: the shared title bar only redraws when the title or subtitle
    // actually changes, not on every frame of dragging text around the preview.
    val studioActions: @Composable RowScope.() -> Unit = remember(haptics, viewModel, runOrConfirm) {
        {
            IconButton(onClick = {
                haptics.click()
                currentOnOpenOrders()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = "My orders")
            }
            IconButton(onClick = { showDesigns = true }) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "My designs")
            }
            IconButton(onClick = {
                haptics.click()
                runOrConfirm(viewModel::newDesign)
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "New design")
            }
        }
    }
    TabTitle(
        destination = TopLevelDestination.Studio,
        title = "Creative Studio",
        subtitle = state.design.name + if (state.hasUnsavedChanges) " · unsaved" else "",
        actions = studioActions,
    )

    Scaffold(
        contentWindowInsets = tabScreenInsets(),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Only the top padding is applied here; the bottom padding goes inside the scrolling
        // controls so they can scroll behind the floating navigation pill.
        val bottomPadding = padding.calculateBottomPadding()
        // Foldables: where this area sits on the screen, to line the layout up with the fold.
        var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val fold = com.woodimension.app.designsystem.rememberFoldPosture()
        val density = androidx.compose.ui.platform.LocalDensity.current
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                // Keeps clear of the side pill (no content here scrolls sideways).
                .sideBarPadding()
                // Shrink above the keyboard so the text fields can scroll into view while typing.
                .imePadding()
                // Where the content starts on screen (after the padding), to line it up with a fold.
                .onGloballyPositioned { origin = it.positionInWindow() },
        ) {
            // Side by side on wide screens, and on short ones (a phone turned sideways), where a
            // preview on top would leave the controls little or no room.
            val wide = maxWidth >= 720.dp || (maxWidth > maxHeight && maxHeight < 480.dp)
            // Build the preview on Studio's first frame and the controls on the next, so opening
            // Studio is split over two lighter frames instead of one heavy one. (During the
            // screen change the page is still sliding in, so the one-frame wait isn't visible.)
            var controlsReady by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                controlsReady = true
            }
            // Read here: inside Column, the BoxWithConstraintsScope receiver is hidden
            // by Compose's @LayoutScopeMarker DSL marker.
            // Never more than half the height, so the controls below always keep room.
            // Half-open foldable: like a laptop, the preview stands on the top half and the controls lie on the
            // bottom half; like a book, the preview is on one side of the fold and the controls on the other.
            val tabletop = (fold as? com.woodimension.app.designsystem.FoldPosture.Tabletop)?.let {
                with(density) { (it.foldTop - origin.y).toDp() to (it.foldBottom - it.foldTop).toDp() }
            }?.takeIf { it.first > 180.dp && it.first < maxHeight - 160.dp }
            val book = (fold as? com.woodimension.app.designsystem.FoldPosture.Book)?.let {
                with(density) { (it.foldLeft - origin.x).toDp() to (it.foldRight - it.foldLeft).toDp() }
            }?.takeIf { it.first > 240.dp && it.first < maxWidth - 240.dp }
            val previewHeight = tabletop?.first
                ?: (maxHeight * 0.42f).coerceIn(220.dp, 380.dp).coerceAtMost(maxHeight * 0.5f)
            if (book != null || (wide && tabletop == null)) {
                Row(Modifier.fillMaxSize().padding(bottom = bottomPadding).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp + (book?.second ?: 0.dp))) {
                    PreviewCard(
                        state.design, viewModel::moveText, previewLayer,
                        if (book != null) Modifier.width(book.first - 16.dp).fillMaxHeight() else Modifier.weight(1f).fillMaxHeight(),
                    )
                    if (controlsReady) {
                        StudioControls(
                            state = state,
                            viewModel = viewModel,
                            onExportImage = exportImage,

                            // Reset throws the design away, so it asks first if there are unsaved changes.

                            onReset = { runOrConfirm(viewModel::resetDesign) },
                            onCloseUp = { showCloseUp = true },
                            giftVersion = giftVersion,
                            onGiftVersion = { giftVersion = it },
                            onRealSize = { showRealSize = true },
                            onSeeInRoom = seeInRoom,
                            onOpenIdeas = onOpenIdeas,
                            exporting = exporting,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    PreviewCard(
                        state.design,
                        viewModel::moveText,
                        previewLayer,
                        Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    // Keeps the controls off the fold itself.
                    tabletop?.let { Spacer(Modifier.height(it.second)) }
                    if (controlsReady) {
                        StudioControls(
                            state = state,
                            viewModel = viewModel,
                            onExportImage = exportImage,

                            // Reset throws the design away, so it asks first if there are unsaved changes.

                            onReset = { runOrConfirm(viewModel::resetDesign) },
                            onCloseUp = { showCloseUp = true },
                            giftVersion = giftVersion,
                            onGiftVersion = { giftVersion = it },
                            onRealSize = { showRealSize = true },
                            onSeeInRoom = seeInRoom,
                            onOpenIdeas = onOpenIdeas,
                            exporting = exporting,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showDesigns) {
        ModalBottomSheet(
            onDismissRequest = { showDesigns = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SavedDesignsSheet(
                designs = savedDesigns,
                currentId = state.design.id,
                onOpen = { design ->
                    showDesigns = false
                    if (design.id != state.design.id) runOrConfirm { viewModel.load(design.id) }
                },
                onDelete = { designToDelete = it },
                onRename = { designToRename = it },
                onDuplicate = { viewModel.duplicate(it.id) },
                onCompare = {
                    showDesigns = false
                    onCompare()
                },
            )
        }
    }

    if (showCloseUp) {
        EngravingCloseUpDialog(state.design, onPickDepth = viewModel::selectDepth, onDismiss = { showCloseUp = false })
    }
    if (showRealSize) {
        RealSizeDialog(state.design, onDismiss = { showRealSize = false })
    }

    designToRename?.let { design ->
        RenameDesignDialog(
            initial = design.name,
            onDismiss = { designToRename = null },
            onRename = { name ->
                viewModel.rename(design.id, name)
                designToRename = null
            },
        )
    }

    // Studio was opened to show something else ("Design yours" or Profile › Edit) while
    // unsaved work existed: ask before replacing it.
    state.pendingRequest?.let { request ->
        val target = when (request) {
            is StudioRequest.Open -> "the design you chose"
            is StudioRequest.Start -> "a new ${request.category.shortName.lowercase()} design"
        }
        AlertDialog(
            onDismissRequest = viewModel::keepEditing,
            title = { Text("You have unsaved changes") },
            text = { Text("\"${state.design.name}\" has changes that haven't been saved. Save them before opening $target?") },
            confirmButton = {
                Row {
                    TextButton(onClick = viewModel::discardAndContinue) { Text("Discard") }
                    TextButton(onClick = viewModel::saveAndContinue) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = viewModel::keepEditing) { Text("Keep editing") } },
        )
    }

    designToDelete?.let { design ->
        DeleteDesignDialog(
            name = design.name,
            onConfirm = {
                viewModel.delete(design.id)
                designToDelete = null
            },
            onDismiss = { designToDelete = null },
        )
    }

    pendingDiscard?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingDiscard = null },
            title = { Text("Discard unsaved changes?") },
            text = { Text("Your changes to \"${state.design.name}\" haven't been saved.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDiscard = null
                    action()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDiscard = null }) { Text("Keep editing") }
            },
        )
    }
}

@Composable
private fun PreviewCard(design: Design, onDrag: (Float, Float) -> Unit, layer: GraphicsLayer, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.surfaceContainer
    Surface(modifier = modifier, shape = RoundedCornerShape(40.dp), color = color) {
        Box {
            DesignPreview(
                design = design,
                holeColor = color,
                onDragText = onDrag,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    // Draws the preview into the export layer, then shows that layer.
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
                    .semantics { contentDescription = "Live preview of ${design.name}. ${design.summaryRows().take(5).joinToString { "${it.first}: ${it.second}" }}" },
            )
            Tag(
                "${design.wood.displayName} · live preview",
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
            )
            Text(
                "Drag the text to move it",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun ControlHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier
            .padding(top = 16.dp, bottom = 6.dp)
            .semantics { heading() },
    )
}

@Composable
private fun StudioControls(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onReset: () -> Unit,
    onExportImage: () -> Unit,
    onCloseUp: () -> Unit,
    onRealSize: () -> Unit,
    onSeeInRoom: (() -> Unit)?,
    onOpenIdeas: (com.woodimension.app.data.model.ProductCategory) -> Unit,
    giftVersion: Boolean,
    onGiftVersion: (Boolean) -> Unit,
    exporting: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val design = state.design
    val haptics = rememberWoodHaptics()
    val brandFamily = rememberBrandFontFamily()
    // Sections fade in quickly as they scroll into view (RevealMotion in Motion.kt).
    val reveal = rememberRevealOnScrollState()

    // Photos no design uses any more are deleted from the phone when Studio opens.
    CleanUpUnusedPhotos(viewModel::photosInUse)

    // Lazy: only the sections on screen are built when Studio opens; the rest are built as
    // you scroll. Building every chip, swatch and button up front caused a pause on entry.
    LazyColumn(modifier, contentPadding = contentPadding) {
      // Price estimate, approximate size and size advice, right under the preview.
      revealItem(reveal, "check") {
        DesignCheckCard(design, onCloseUp = onCloseUp, onRealSize = onRealSize, onSeeInRoom = onSeeInRoom, modifier = Modifier.padding(top = 8.dp))
      }
      revealItem(reveal, "name") {
        OutlinedTextField(
            value = design.name,
            onValueChange = viewModel::setName,
            label = { Text("Design name") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
      }

      revealItem(reveal, "product") {
       Column {
        ControlHeader("Product")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Design.studioCategories.forEach { category ->
                FilterChip(
                    selected = design.category == category,
                    onClick = {
                        haptics.tick()
                        viewModel.selectCategory(category)
                    },
                    label = { Text(category.shortName) },
                )
            }
            FilterChip(selected = false, onClick = {}, enabled = false, label = { Text("More products coming soon") })
        }
        if (com.woodimension.app.data.model.DesignIdeas.forCategory(design.category).isNotEmpty()) {
            TextButton(onClick = { haptics.tick(); onOpenIdeas(design.category) }) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ideas for ${design.category.shortName.lowercase()}s")
            }
        }
       }
      }

      revealItem(reveal, "wood") {
       Column {
        ControlHeader("Wood")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WoodType.entries.forEach { wood ->
                WoodOption(
                    wood = wood,
                    selected = design.wood == wood,
                    onClick = {
                        haptics.tick()
                        viewModel.selectWood(wood)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
       }
      }

      revealItem(reveal, "shape") {
       Column {
        ControlHeader("Shape")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DesignShape.forCategory(design.category).forEach { shape ->
                FilterChip(
                    selected = design.shape == shape,
                    onClick = {
                        haptics.tick()
                        viewModel.selectShape(shape)
                    },
                    label = { Text(shape.displayName) },
                    leadingIcon = { ShapeGlyph(shape) },
                )
            }
        }
        // Keychains come in three real sizes; the shape fits inside each size's box.
        if (design.category == com.woodimension.app.data.model.ProductCategory.Keychain) {
            ControlHeader("Size")
            val unit = com.woodimension.app.designsystem.LocalMeasurementUnit.current
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.woodimension.app.data.model.KeychainSize.entries.forEach { size ->
                    val piece = design.copy(size = size).pieceSize()
                    FilterChip(
                        selected = design.size == size,
                        onClick = {
                            haptics.tick()
                            viewModel.selectSize(size)
                        },
                        label = { Text("${size.label} · ${Measurements.size(piece, unit)}") },
                    )
                }
            }
        }
       }
      }

      revealItem(reveal, "text") {
       Column {
        ControlHeader("Personalised text")
        OutlinedTextField(
            value = design.text,
            onValueChange = viewModel::setText,
            label = { Text("Name, initials or a short message") },
            singleLine = true,
            supportingText = { Text("${design.text.length}/${Design.MAX_TEXT_LENGTH}") },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )
       }
      }

      if (design.category.takesPhoto) {
        revealItem(reveal, "photo") {
         Column {
          ControlHeader("Your photo (optional)")
          PhotoSection(design, onChange = viewModel::changePhoto, onTick = { haptics.tick() })
         }
        }
      }

      revealItem(reveal, "font") {
       Column {
        ControlHeader("Engraving font")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EngravingFont.entries.forEach { font ->
                FilterChip(
                    selected = design.font == font,
                    onClick = {
                        haptics.tick()
                        viewModel.selectFont(font)
                    },
                    label = { Text(font.displayName, fontFamily = font.rememberFontFamily()) },
                )
            }
        }
       }
      }

      revealItem(reveal, "sizeDepth") {
       Column {
        ControlHeader("Text size")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TextSize.entries.forEachIndexed { index, size ->
                SegmentedButton(
                    selected = design.textSize == size,
                    onClick = {
                        haptics.tick()
                        viewModel.selectTextSize(size)
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = TextSize.entries.size),
                ) { Text(size.label) }
            }
        }

        ControlHeader("Engraving depth")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            EngravingDepth.entries.forEachIndexed { index, depth ->
                SegmentedButton(
                    selected = design.depth == depth,
                    onClick = {
                        haptics.tick()
                        viewModel.selectDepth(depth)
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = EngravingDepth.entries.size),
                ) { Text(depth.displayName) }
            }
        }
       }
      }

      revealItem(reveal, "pattern") {
       Column {
        ControlHeader("Decorative pattern")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DecorativePattern.entries.forEach { pattern ->
                FilterChip(
                    selected = design.pattern == pattern,
                    onClick = {
                        haptics.tick()
                        viewModel.selectPattern(pattern)
                    },
                    label = { Text(pattern.displayName) },
                )
            }
        }
       }
      }

      revealItem(reveal, "position") {
       Column {
        ControlHeader("Text position")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NudgeButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Move text left") { viewModel.moveText(-NUDGE, 0f) }
            NudgeButton(Icons.Rounded.KeyboardArrowUp, "Move text up") { viewModel.moveText(0f, -NUDGE) }
            NudgeButton(Icons.Rounded.KeyboardArrowDown, "Move text down") { viewModel.moveText(0f, NUDGE) }
            NudgeButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Move text right") { viewModel.moveText(NUDGE, 0f) }
            TextButton(onClick = viewModel::centreText) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Centre")
            }
        }
       }
      }

      if (design.category == com.woodimension.app.data.model.ProductCategory.Keychain) {
        revealItem(reveal, "back") {
         Column {
          ControlHeader("Back")
          BackSection(design, onChange = viewModel::changeBack, onBackText = viewModel::setBackText, onTick = { haptics.tick() })
         }
        }
      }

      revealItem(reveal, "summary") {
        DesignSummaryCard(design, state.hasUnsavedChanges, Modifier.padding(top = 24.dp))
      }

      revealItem(reveal, "actions") {
       Column {
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = viewModel::undo, enabled = state.canUndo) { Text("Undo") }
            TextButton(onClick = viewModel::redo, enabled = state.canRedo) { Text("Redo") }
            TextButton(onClick = onReset) { Text("Reset") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExpressiveButton(
                text = "Save",
                onClick = viewModel::save,
                icon = Icons.Rounded.Save,
                style = ExpressiveButtonStyle.Tonal,
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            )
            ExpressiveButton(
                text = "Finish & share spec",
                onClick = viewModel::finishAndExport,
                icon = Icons.Rounded.Share,
                enabled = !state.isSaving && (design.text.isNotBlank() || design.hasPhoto || design.hasBackPhoto),
                modifier = Modifier.weight(1.4f),
            )
        }
        if (design.text.isBlank() && !design.hasPhoto && !design.hasBackPhoto) {
            Text(
                "Add personalised text or a photo to finish your design.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        // From design to a real piece: review everything, then request manufacturing.
        ExpressiveButton(
            text = "Review & request",
            onClick = {
                haptics.click()
                viewModel.reviewAndRequest()
            },
            icon = Icons.Rounded.Handyman,
            large = true,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        // Gift version of what's shared below and by "Finish & share spec".
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = giftVersion, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onGiftVersion)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Redeem, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Gift version", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Shares say \"Made for you\", without the reference or technical details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = giftVersion, onCheckedChange = null)
        }
        Spacer(Modifier.height(8.dp))
        ExpressiveButton(
            text = if (exporting) "Creating image…" else if (giftVersion) "Share gift picture" else "Export preview image",
            onClick = {
                haptics.click()
                onExportImage()
            },
            icon = Icons.Rounded.Image,
            style = ExpressiveButtonStyle.Outlined,
            enabled = !exporting,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        DemoNotice(
            "Saving keeps designs on this phone as drafts. Review & request sends a manufacturing request, which becomes an order only " +
                "once Woodimension approves the design and confirms the price. Exporting just shares a picture or specification.",
        )
        Spacer(Modifier.height(24.dp))
       }
      }
    }
}

@Composable
private fun NudgeButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val haptics = rememberWoodHaptics()
    FilledTonalIconButton(onClick = {
        haptics.tick()
        onClick()
    }) {
        Icon(icon, contentDescription = label)
    }
}

@Composable
private fun WoodOption(wood: WoodType, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (base, grain) = when (wood) {
        WoodType.Birch -> WoodBrand.BirchWood to WoodBrand.BirchGrain
        WoodType.Spruce -> WoodBrand.SpruceWood to WoodBrand.SpruceGrain
    }
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Surface(
        onClick = onClick,
        enabled = wood.isAvailable,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(if (selected) 3.dp else 1.dp, border),
    ) {
        Column(Modifier.padding(10.dp)) {
            WoodSwatch(base, grain, seed = wood.ordinal + 21, modifier = Modifier.fillMaxWidth().height(56.dp))
            Spacer(Modifier.height(8.dp))
            Text(wood.displayName, style = MaterialTheme.typography.titleSmall)
            Text(
                if (wood.isAvailable) "Available" else "Coming soon",
                style = MaterialTheme.typography.labelMedium,
                color = if (wood.isAvailable) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ShapeGlyph(shape: DesignShape) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(18.dp)) {
        val box = size.minDimension
        val w = if (shape.aspect >= 1f) box else box * shape.aspect
        val h = if (shape.aspect >= 1f) box / shape.aspect else box
        val left = (size.width - w) / 2f
        val top = (size.height - h) / 2f
        drawPath(shape.outline(Rect(left, top, left + w, top + h)), color, style = Stroke(width = 1.5.dp.toPx()))
    }
}

private val updatedFormatter: DateTimeFormatter = com.woodimension.app.ui.common.IrishDates.date

@Composable
private fun SavedDesignsSheet(
    designs: List<Design>,
    currentId: Long,
    onOpen: (Design) -> Unit,
    onDelete: (Design) -> Unit,
    onRename: (Design) -> Unit,
    onDuplicate: (Design) -> Unit,
    onCompare: () -> Unit,
) {
    Column(Modifier.navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "My designs",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            if (designs.isNotEmpty()) {
                TextButton(onClick = onCompare) {
                    Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compare")
                }
            }
        }
        if (designs.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.FolderOpen,
                title = "No saved designs yet",
                message = "Tap Save in Creative Studio to keep a design here.",
            )
        } else {
            LazyColumn(Modifier.heightIn(max = 520.dp)) {
                items(designs, key = { it.id }) { design ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(design) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            DesignPreview(design, Modifier.size(72.dp), holeColor = MaterialTheme.colorScheme.surfaceContainer)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(design.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${design.category.shortName} · ${design.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate().format(updatedFormatter)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (design.reference.isNotBlank()) {
                                Text(
                                    design.reference,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                if (design.isComplete) Tag("Complete")
                                if (design.id == currentId) {
                                    Tag(
                                        "Open",
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                        DesignMenu(
                            name = design.name,
                            onRename = { onRename(design) },
                            onDuplicate = { onDuplicate(design) },
                            onDelete = { onDelete(design) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** The square image the AR piece is cut from: sharp enough for a few centimetres of wood up close. */
private const val AR_IMAGE_PX = 1600
