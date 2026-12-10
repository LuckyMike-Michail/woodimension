package com.woodimension.app.ui.catalog

import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import com.woodimension.app.data.model.ShopAvailability
import com.woodimension.app.data.model.PriceBand
import com.woodimension.app.data.model.ShopSort
import com.woodimension.app.data.model.ShopFilter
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

    /** What the Shop shows: product types, prices, woods, availability and order. Kept while the app is open. */
    private val _filter = MutableStateFlow(ShopFilter())
    val filter: StateFlow<ShopFilter> = _filter.asStateFlow()

    init {
        load()
    }

    fun setFilter(value: ShopFilter) = _filter.update { value }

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

/** A filter asked for from elsewhere (Home's categories), picked up when the Shop opens. */
object ShopLink {
    var pending by androidx.compose.runtime.mutableStateOf<ShopFilter?>(null)
}

/**
 * The Shop tab: every product Woodimension makes, or will make, with a Filter button for product type, price, wood,
 * availability and order.
 */
@Composable
fun CatalogueScreen(
    onOpenProduct: (String) -> Unit,
    /** Used by the product pane beside the list on wide screens. */
    onDesign: (categoryId: String) -> Unit = {},
    onRegister: () -> Unit = {},
    onIdeas: (categoryId: String) -> Unit = {},
    viewModel: CatalogueViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val haptics = rememberWoodHaptics()
    var filtering by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    ShopLink.pending?.let { asked ->
        androidx.compose.runtime.LaunchedEffect(asked) {
            viewModel.setFilter(asked)
            ShopLink.pending = null
        }
    }
    com.woodimension.app.ui.TabTitle(
        destination = com.woodimension.app.ui.navigation.TopLevelDestination.Shop,
        title = "Shop",
        actions = {
            androidx.compose.material3.BadgedBox(
                badge = { if (filter.activeCount > 0) androidx.compose.material3.Badge { Text(filter.activeCount.toString()) } },
                modifier = Modifier.padding(end = 8.dp),
            ) {
                androidx.compose.material3.IconButton(onClick = { haptics.click(); filtering = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = if (filter.activeCount > 0) "Filter, ${filter.activeCount} on" else "Filter")
                }
            }
        },
    )
    Scaffold(contentWindowInsets = com.woodimension.app.ui.tabScreenInsets()) { padding ->
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            // A plain crossfade, which also suits Reduce motion.
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "catalogueState",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            when (current) {
                CatalogueState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WoodLoadingIndicator(Modifier.size(72.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Loading the shop…", style = MaterialTheme.typography.titleSmall)
                    }
                }
                is CatalogueState.Error -> EmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Shop unavailable",
                    message = current.message,
                    actionLabel = "Try again",
                    onAction = viewModel::load,
                    modifier = Modifier.padding(top = padding.calculateTopPadding() + 48.dp),
                )
                is CatalogueState.Loaded -> androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    val products = remember(current.products, filter) { filter.apply(current.products) { it.isStudioReady } }
                    // Tablets and unfolded foldables: the list on the left, the chosen product beside it.
                    val fold = com.woodimension.app.designsystem.rememberFoldPosture() as? com.woodimension.app.designsystem.FoldPosture.Book
                    var paneOrigin by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    // A foldable held like a book: the list on one page, the product on the other.
                    val foldAt = fold?.let { with(density) { (it.foldLeft - paneOrigin).toDp() } }?.takeIf { it > 280.dp && it < maxWidth - 280.dp }
                    val twoPane = maxWidth >= 840.dp || foldAt != null
                    var selectedId by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
                    val selected = products.firstOrNull { it.id == selectedId } ?: products.firstOrNull()
                    val side = com.woodimension.app.ui.sideBarContentPadding(horizontal = 16.dp)
                    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxSize().onGloballyPositioned { paneOrigin = it.positionInWindow().x },
                    ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        contentPadding = PaddingValues(
                            start = side.calculateStartPadding(layoutDirection), end = side.calculateEndPadding(layoutDirection),
                            top = padding.calculateTopPadding() + 8.dp,
                            bottom = padding.calculateBottomPadding() + 32.dp,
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
                            ShopSummary(
                                filter = filter, shown = products.size, total = current.products.size,
                                onChange = { haptics.tick(); viewModel.setFilter(it) },
                                onOpenFilter = { haptics.click(); filtering = true },
                            )
                        }
                        if (products.isEmpty()) {
                            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                                EmptyState(
                                    icon = Icons.Rounded.Inventory2,
                                    title = "No products to show",
                                    message = if (filter.activeCount > 0) "Nothing matches this filter." else "The shop is empty right now. Check back after the next update.",
                                    actionLabel = if (filter.activeCount > 0) "Clear the filter" else null,
                                    onAction = if (filter.activeCount > 0) ({ viewModel.setFilter(filter.clearedKeepingSort()) }) else null,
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
                            selected, onDesign, onRegister, onIdeas,
                            Modifier.weight(if (foldAt != null) 1f else 0.55f).fillMaxHeight().padding(bottom = padding.calculateBottomPadding()),
                            topInset = padding.calculateTopPadding(),
                        )
                    }
                    }
                }
            }
        }
    }
    if (filtering) {
        val all = (state as? CatalogueState.Loaded)?.products.orEmpty()
        ShopFilterSheet(
            filter = filter,
            products = all,
            onChange = { haptics.tick(); viewModel.setFilter(it) },
            onDismiss = { filtering = false },
        )
    }
}

/** Above the products: how many are shown, and the filter's choices as chips you can take off one by one. */
@Composable
private fun ShopSummary(filter: ShopFilter, shown: Int, total: Int, onChange: (ShopFilter) -> Unit, onOpenFilter: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Every piece is personalised and made to order, including the ones still on their way. Prices are starting prices, paid when you collect.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            androidx.compose.material3.AssistChip(
                onClick = onOpenFilter,
                label = { Text(if (filter.activeCount > 0) "Filter (${filter.activeCount})" else "Filter") },
                leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            if (filter.sort != ShopSort.Featured) {
                androidx.compose.material3.InputChip(
                    selected = true, onClick = { onChange(filter.copy(sort = ShopSort.Featured)) },
                    label = { Text(filter.sort.label) },
                    trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Sort by featured instead", modifier = Modifier.size(16.dp)) },
                )
            }
            filter.categories.forEach { c -> RemovableChip(c.shortName) { onChange(filter.copy(categories = filter.categories - c)) } }
            filter.prices.forEach { p -> RemovableChip(p.label) { onChange(filter.copy(prices = filter.prices - p)) } }
            filter.woods.forEach { w -> RemovableChip(w.displayName) { onChange(filter.copy(woods = filter.woods - w)) } }
            filter.availability.forEach { a -> RemovableChip(a.label) { onChange(filter.copy(availability = filter.availability - a)) } }
            if (filter.studioOnly) RemovableChip("Design in Creative Studio") { onChange(filter.copy(studioOnly = false)) }
        }
        Text(
            if (filter.activeCount > 0) "Showing $shown of $total products" else "$total products",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    androidx.compose.material3.InputChip(
        selected = true, onClick = onRemove,
        label = { Text(label) },
        trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove $label", modifier = Modifier.size(16.dp)) },
    )
}

/** The Filter sheet: product type, price, wood, availability, Creative Studio and order. Changes apply straight away. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ShopFilterSheet(filter: ShopFilter, products: List<CatalogProduct>, onChange: (ShopFilter) -> Unit, onDismiss: () -> Unit) {
    val shown = remember(filter, products) { filter.apply(products) { it.isStudioReady }.size }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Filter", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })

            FilterGroup("Sort by") {
                ShopSort.entries.forEach { s ->
                    FilterChip(selected = filter.sort == s, onClick = { onChange(filter.copy(sort = s)) }, label = { Text(s.label) })
                }
            }
            FilterGroup("Product") {
                // Only the types the shop has, in the catalogue's order.
                products.map { it.category }.distinct().forEach { c ->
                    FilterChip(
                        selected = c in filter.categories,
                        onClick = { onChange(filter.copy(categories = filter.categories.toggle(c))) },
                        label = { Text(c.shortName) },
                    )
                }
            }
            FilterGroup("Price (starting from)") {
                PriceBand.entries.forEach { p ->
                    FilterChip(selected = p in filter.prices, onClick = { onChange(filter.copy(prices = filter.prices.toggle(p))) }, label = { Text(p.label) })
                }
            }
            FilterGroup("Wood") {
                com.woodimension.app.data.model.WoodType.entries.forEach { w ->
                    FilterChip(
                        selected = w in filter.woods,
                        onClick = { onChange(filter.copy(woods = filter.woods.toggle(w))) },
                        label = { Text(if (w.isAvailable) w.displayName else "${w.displayName} (coming soon)") },
                    )
                }
            }
            FilterGroup("Availability") {
                ShopAvailability.entries.forEach { a ->
                    FilterChip(selected = a in filter.availability, onClick = { onChange(filter.copy(availability = filter.availability.toggle(a))) }, label = { Text(a.label) })
                }
            }
            FilterGroup("Creative Studio") {
                FilterChip(
                    selected = filter.studioOnly,
                    onClick = { onChange(filter.copy(studioOnly = !filter.studioOnly)) },
                    label = { Text("Design in Creative Studio") },
                    leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextButton(onClick = { onChange(filter.clearedKeepingSort()) }, enabled = filter.activeCount > 0) { Text("Clear all") }
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.Button(onClick = onDismiss) { Text(if (shown == 1) "Show 1 product" else "Show $shown products") }
            }
        }
    }
}

@Composable
private fun FilterGroup(title: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { chips() }
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onDesign: (categoryId: String) -> Unit,
    onRegister: () -> Unit,
    onIdeas: (categoryId: String) -> Unit = {},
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
            ProductDetailContent(product, onDesign, onRegister, onIdeas, Modifier.fadingContent(fade).paddingExceptTop(padding), topInset = padding.calculateTopPadding())
        }
    }
}

@Composable
private fun ProductDetailContent(
    product: CatalogProduct,
    onDesign: (categoryId: String) -> Unit,
    onRegister: () -> Unit,
    onIdeas: (categoryId: String) -> Unit,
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
                if (com.woodimension.app.data.model.DesignIdeas.forCategory(product.category).isNotEmpty()) {
                    ExpressiveButton(
                        text = "Start from an idea",
                        onClick = { onIdeas(product.category.id) },
                        icon = Icons.Rounded.Lightbulb,
                        style = ExpressiveButtonStyle.Tonal,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            ExpressiveButton(
                text = "Already own one? Register it",
                onClick = onRegister,
                icon = Icons.Rounded.ConfirmationNumber,
                style = ExpressiveButtonStyle.Tonal,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "To order one, design it in Creative Studio and send it from Review & request. You pay when you collect.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
