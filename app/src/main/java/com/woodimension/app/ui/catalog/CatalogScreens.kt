package com.woodimension.app.ui.catalog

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.woodimension.app.data.content.CareContent
import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.repository.CatalogRepository
import com.woodimension.app.designsystem.component.ExpandableCard
import com.woodimension.app.designsystem.component.ExpressiveButton
import com.woodimension.app.designsystem.component.ExpressiveButtonStyle
import com.woodimension.app.designsystem.component.MorphingIconBlob
import com.woodimension.app.designsystem.component.ProductImage
import com.woodimension.app.designsystem.component.Tag
import com.woodimension.app.ui.AppViewModelProvider
import com.woodimension.app.ui.common.CatalogProductCard
import com.woodimension.app.ui.discover.DiscoverViewModel
import com.woodimension.app.ui.navigation.Routes

class ProductDetailViewModel(savedStateHandle: SavedStateHandle, catalog: CatalogRepository) : ViewModel() {
    private val productId: String = checkNotNull(savedStateHandle.get<String>(Routes.ARG_PRODUCT_ID))
    val product: CatalogProduct? = catalog.product(productId)
}

@Composable
fun CatalogueScreen(
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val products = state.products
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Product catalogue") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 168.dp),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(products, key = { it.id }) { product ->
                CatalogProductCard(product, onClick = { onOpenProduct(product.id) })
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product?.category?.shortName ?: "Product") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        if (product == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Product not found.")
            }
        } else {
            ProductDetailContent(product, onDesign, onRegister, Modifier.padding(padding))
        }
    }
}

@Composable
private fun ProductDetailContent(
    product: CatalogProduct,
    onDesign: (categoryId: String) -> Unit,
    onRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canDesign = product.category in Design.studioCategories
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProductImage(
                category = product.category,
                imageRes = product.imageRes,
                shape = RoundedCornerShape(40.dp),
                showPlaceholderLabel = product.imageRes == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f),
            )
            Text(product.name, style = MaterialTheme.typography.headlineMedium)
            Text(product.tagline, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(product.priceLabel, style = MaterialTheme.typography.titleLarge)
            Text("Indicative price. Final price depends on size and personalisation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(product.description, style = MaterialTheme.typography.bodyLarge)

            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Personalisation", style = MaterialTheme.typography.titleMedium)
                    product.personalisationOptions.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                    Spacer(Modifier.height(8.dp))
                    Text("Wood", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        product.woods.forEach { wood ->
                            if (wood.isAvailable) {
                                Tag("${wood.displayName} · available")
                            } else {
                                Tag(
                                    "${wood.displayName} · coming soon",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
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
            } else {
                Text(
                    "Creative Studio support for ${product.category.shortName.lowercase()}s is coming soon.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
