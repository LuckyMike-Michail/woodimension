package com.woodimension.app.ui.catalog

import androidx.compose.foundation.layout.width

import androidx.compose.ui.layout.positionInWindow

import androidx.compose.ui.layout.onGloballyPositioned

import androidx.compose.runtime.setValue

import androidx.compose.ui.semantics.stateDescription

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.border

import com.woodimension.app.ui.rememberScreenFade
import com.woodimension.app.ui.fadingContent
import com.woodimension.app.ui.fadingTopBar
import com.woodimension.app.ui.barColors
import com.woodimension.app.ui.paddingExceptTop
import com.woodimension.app.designsystem.component.CircleBackButton
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.content.CareContent
import com.woodimension.app.data.diagnostics.AppErrorLog
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.designsystem.component.EmptyState
import com.woodimension.app.designsystem.component.ExpandableCard
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.component.InfoRow
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.designsystem.component.WoodLoadingIndicator
import com.woodimension.app.designsystem.rememberWoodHaptics
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.common.AvailabilityTag
import com.woodimension.app.ui.common.CatalogProductCard
import com.woodimension.app.ui.common.isStudioReady
import com.woodimension.app.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProductDetailViewModel(savedStateHandle: SavedStateHandle, catalog: CatalogRepository) : ViewModel() {
    private val productId: String = checkNotNull(savedStateHandle.get<String>(Routes.ARG_PRODUCT_ID))
    val product: CatalogProduct? = catalog.product(productId)
}

/** What the catalogue screen shows. */
sealed interface CatalogueState {
    data object Loading : CatalogueState
    data class Loaded(val products: List<CatalogProduct>) : CatalogueState
    data class Error(val message: String) : CatalogueState
}

class CatalogueViewModel(private val catalog: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow<CatalogueState>(CatalogueState.Loading)
    val state: StateFlow<CatalogueState> = _state.asStateFlow()

    /** "Only products I can design in Creative Studio". */
    private val _studioOnly = MutableStateFlow(false)
    val studioOnly: StateFlow<Boolean> = _studioOnly.asStateFlow()

    init {
        load()
    }

    fun setStudioOnly(value: Boolean) = _studioOnly.update { value }

    fun load() {
        _state.value = CatalogueState.Loading
        viewModelScope.launch {
            _state.value = try {
                CatalogueState.Loaded(catalog.loadProducts())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppErrorLog.record("Catalogue", e)
                CatalogueState.Error("The catalogue couldn't be loaded. Check your connection and try again.")
            }
        }
    }
}

@Composable
fun CatalogueScreen(
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    /** Used by the product pane beside the list on wide screens. */
    onDesign: (categoryId: String) -> Unit = {},
    onRegister: () -> Unit = {},
    viewModel: CatalogueViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val studioOnly by viewModel.studioOnly.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = rememberWoodHaptics()
    val fade = rememberScreenFade()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                LargeTopAppBar(
                    colors = fade.barColors(),
                    title = { Text("Product catalogue", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            // A plain crossfade, which also suits Reduce motion.
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "catalogueState",
            modifier = Modifier.fillMaxSize().fadingContent(fade),
        ) { current ->
            when (current) {
                CatalogueState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WoodLoadingIndicator(Modifier.size(72.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Loading the catalogue…", style = MaterialTheme.typography.titleSmall)
                    }
                }
                is CatalogueState.Error -> EmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Catalogue unavailable",
                    message = current.message,
                    actionLabel = "Try again",
                    onAction = viewModel::load,
                    modifier = Modifier.padding(top = padding.calculateTopPadding() + 48.dp),
                )
                is CatalogueState.Loaded -> androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val products = if (studioOnly) current.products.filter { it.isStudioReady } else current.products
                    // Tablets and unfolded foldables: the list on the left, the chosen product beside it.
                    val fold = com.woodimension.app.designsystem.rememberFoldPosture() as? com.woodimension.app.designsystem.FoldPosture.Book
                    var paneOrigin by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    // A foldable held like a book: the list on one page, the product on the other.
                    val foldAt = fold?.let { with(density) { (it.foldLeft - paneOrigin).toDp() } }?.takeIf { it > 280.dp && it < maxWidth - 280.dp }
                    val twoPane = maxWidth >= 840.dp || foldAt != null
                    var selectedId by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
                    val selected = products.firstOrNull { it.id == selectedId } ?: products.firstOrNull()
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxSize().onGloballyPositioned { paneOrigin = it.positionInWindow().x },
                    ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 168.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp,
                            top = padding.calculateTopPadding(),
                            bottom = padding.calculateBottomPadding() + 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = when {
                            foldAt != null -> Modifier.width(foldAt).fillMaxHeight()
                            twoPane -> Modifier.weight(0.45f).fillMaxHeight()
                            else -> Modifier.fillMaxSize()
                        },
                    ) {
                        item(key = "intro", span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Every piece is personalised and made to order. Prices are indicative starting prices; ordering isn't available in the app yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FilterChip(
                                    selected = studioOnly,
                                    onClick = {
                                        haptics.tick()
                                        viewModel.setStudioOnly(!studioOnly)
                                    },
                                    label = { Text("Design in Creative Studio") },
                                    leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                )
                            }
                        }
                        if (products.isEmpty()) {
                            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                                EmptyState(
                                    icon = Icons.Rounded.Inventory2,
                                    title = "No products to show",
                                    message = if (studioOnly) "No products match this filter." else "The catalogue is empty right now. Check back after the next update.",
                                    actionLabel = if (studioOnly) "Show all products" else null,
                                    onAction = if (studioOnly) ({ viewModel.setStudioOnly(false) }) else null,
                                )
                            }
                        }
                        items(products, key = { it.id }) { product ->
                            val chosen = twoPane && product.id == selected?.id
                            CatalogProductCard(
                                product,
                                onClick = { if (twoPane) selectedId = product.id else onOpenProduct(product.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .then(if (chosen) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large) else Modifier)
                                    .semantics { if (chosen) stateDescription = "Shown beside the list" },
                            )
                        }
                    }
                    if (twoPane && selected != null) {
                        // The product page beside the list; it scrolls on its own.
                        ProductDetailContent(
                            selected, onDesign, onRegister,
                            Modifier.weight(if (foldAt != null) 1f else 0.55f).fillMaxHeight().padding(bottom = padding.calculateBottomPadding()),
                            topInset = padding.calculateTopPadding(),
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onDesign: (categoryId: String) -> Unit,
    onRegister: () -> Unit,
    viewModel: ProductDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val product = viewModel.product
    val fade = rememberScreenFade()
    Scaffold(
        topBar = {
            Box(Modifier.fadingTopBar(fade)) {
                TopAppBar(
                    colors = fade.barColors(),
                    title = { Text(product?.category?.shortName ?: "Product", modifier = Modifier.padding(start = 8.dp)) },
                    navigationIcon = {
                        CircleBackButton(onBack)
                    },
                )
            }
        },
    ) { padding ->
        if (product == null) {
            EmptyState(
                icon = Icons.Rounded.Inventory2,
                title = "Product not found",
                message = "This product isn't in the catalogue any more.",
                actionLabel = "Go back",
                onAction = onBack,
                modifier = Modifier.padding(padding).padding(top = 48.dp),
            )
        } else {
            ProductDetailContent(product, onDesign, onRegister, Modifier.fadingContent(fade).paddingExceptTop(padding), topInset = padding.calculateTopPadding())
        }
    }
}

@Composable
private fun ProductDetailContent(
    product: CatalogProduct,
    onDesign: (categoryId: String) -> Unit,
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
    /** Space for the top bar, inside the scroll so content can pass under the bar. */
    topInset: Dp = 0.dp,
) {
    val canDesign = product.isStudioReady
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                // Starts below the bar, but scrolls up under it.
                .padding(top = topInset)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProductImage(
                category = product.category,
                source = product.image,
                shape = RoundedCornerShape(40.dp),
                showPlaceholderLabel = !product.image.isPhotograph,
                contentDescription = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f),
            )
            Text(product.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(product.tagline, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AvailabilityTag(product.availability)
                if (canDesign) {
                    Tag(
                        "Design it in Creative Studio",
                        icon = Icons.Rounded.Brush,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Text(product.description, style = MaterialTheme.typography.bodyLarge)

            // The facts, in one place. Anything not confirmed says so instead of guessing.
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Details", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Starting price", product.startingPriceLabel)
                    InfoRow("Price range", product.priceLabel)
                    InfoRow("Materials", product.materialsLabel)
                    InfoRow("Dimensions", com.woodimension.app.data.model.Measurements.published(product.dimensionsLabel, com.woodimension.app.designsystem.LocalMeasurementUnit.current))
                    InfoRow("Availability", "${product.availability.label}. ${product.availability.description}")
                    InfoRow(
                        "Customisation",
                        if (canDesign) "Personalised to order. You can design it in Creative Studio." else "Personalised to order. Creative Studio support is coming later.",
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Prices are indicative; the final price depends on size and personalisation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Personalisation options", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    product.personalisationOptions.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                }
            }

            ExpandableCard(
                title = "Looking after it",
                leading = { MorphingIconBlob(Icons.Rounded.Spa, size = 44.dp) },
            ) {
                CareContent.instructionsFor(product.category, product.woods.first()).forEach {
                    Text("•  $it", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (canDesign) {
                ExpressiveButton(
                    text = "Design yours in Creative Studio",
                    onClick = { onDesign(product.category.id) },
                    icon = Icons.Rounded.Brush,
                    large = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ExpressiveButton(
                text = "Already own one? Register it",
                onClick = onRegister,
                icon = Icons.Rounded.ConfirmationNumber,
                style = ExpressiveButtonStyle.Tonal,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Ordering isn't available in the app yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
