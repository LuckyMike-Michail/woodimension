package com.woodimension.studio.ui

import com.woodimension.studio.ui.components.RoundBackButton
import com.woodimension.studio.ui.components.SectionBack
import androidx.compose.ui.semantics.heading
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.woodimension.studio.ui.components.rememberStudioTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.rounded.Inventory2
import com.woodimension.studio.ui.components.ListCard
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.woodimension.shared.ProductAvailability
import com.woodimension.shared.ProductCategoryIds
import com.woodimension.shared.ProductDraft
import com.woodimension.shared.ProductRules
import com.woodimension.shared.ProductStatus
import com.woodimension.studio.cloud.StudioCloud
import com.woodimension.studio.data.Loadable
import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.ProductsRepository
import com.woodimension.studio.data.SaveResult
import com.woodimension.studio.data.StudioProduct
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal val WoodChoices = listOf("birch", "spruce", "oak", "walnut", "ash", "pine")

class ProductsViewModel(cloud: StudioCloud) : ViewModel() {
    private val repository = ProductsRepository(cloud)

    val products: StateFlow<Loadable<List<StudioProduct>>> =
        repository.products().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)

    /** Null: the list. "": a new product. Otherwise the id being edited. */
    private val _editing = MutableStateFlow<String?>(null)
    val editing: StateFlow<String?> = _editing.asStateFlow()
    private var newProductId: String = repository.newId()
    fun edit(id: String?) { _editing.value = id; _problem.value = null; if (id == "") newProductId = repository.newId() }
    val currentNewId: String get() = newProductId

    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _filter = MutableStateFlow<ProductStatus?>(ProductStatus.Published)
    val filter: StateFlow<ProductStatus?> = _filter.asStateFlow()
    fun setFilter(f: ProductStatus?) { _filter.value = f }

    fun save(context: android.content.Context, existing: StudioProduct?, draft: ProductDraft, newPhoto: Uri?, keepPhoto: String?, onSaved: () -> Unit) {
        if (_busy.value) return
        _busy.value = true; _problem.value = null
        viewModelScope.launch {
            val id = existing?.id ?: newProductId
            val photo = try {
                if (newPhoto != null) repository.uploadPhoto(context, id, newPhoto) else keepPhoto
            } catch (e: Exception) {
                _busy.value = false; _problem.value = "The photo couldn't be uploaded: ${e.message?.take(120)}"; return@launch
            }
            when (val r = repository.save(id, existing, draft, photo)) {
                is SaveResult.Saved -> { _busy.value = false; onSaved() }
                is SaveResult.Problem -> { _busy.value = false; _problem.value = r.message }
            }
        }
    }

    fun setStatus(product: StudioProduct, status: ProductStatus) {
        if (_busy.value) return
        _busy.value = true; _problem.value = null
        viewModelScope.launch {
            when (val r = repository.setStatus(product.id, status)) {
                is SaveResult.Saved -> _busy.value = false
                is SaveResult.Problem -> { _busy.value = false; _problem.value = r.message }
            }
        }
    }
}

@Composable
fun ProductsScreen(cloud: StudioCloud) {
    val vm: ProductsViewModel = viewModel(factory = viewModelFactory { initializer { ProductsViewModel(cloud) } })
    val editing by vm.editing.collectAsState()
    val products by vm.products.collectAsState()
    BackHandler(enabled = editing != null) { vm.edit(null) }
    val forward = rememberStudioTransition(forward = true)
    val backward = rememberStudioTransition(forward = false)
    AnimatedContent(targetState = editing, transitionSpec = { if (targetState != null) forward else backward }, label = "products") { e ->
        if (e != null) {
            val existing = (products as? Loadable.Loaded)?.value?.firstOrNull { it.id == e }
            ProductEditor(vm, existing)
        } else {
            ProductList(vm, products)
        }
    }
}

@Composable
private fun ProductList(vm: ProductsViewModel, products: Loadable<List<StudioProduct>>) {
    val filter by vm.filter.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionBack()
            Text("Products", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).semantics { heading() })
            FilledTonalButton(onClick = { vm.edit("") }) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)); Text("  New") }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf<ProductStatus?>(ProductStatus.Published, ProductStatus.Draft, ProductStatus.Archived, null)) { f ->
                val count = (products as? Loadable.Loaded)?.value?.count { f == null || it.status == f }
                val label = (f?.label ?: "All") + if (count != null) " ($count)" else ""
                FilterChip(selected = filter == f, onClick = { vm.setFilter(f) }, label = { Text(label) })
            }
        }
        when (products) {
            Loadable.Loading -> Row(Modifier.fillMaxWidth().padding(32.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading products" })
            }
            is Loadable.Failed -> Card(Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(16.dp)) { Text("Couldn't load products", style = MaterialTheme.typography.titleMedium); Text(products.message) }
            }
            is Loadable.Loaded -> {
                val shown = products.value.filter { filter == null || it.status == filter }
                if (shown.isEmpty()) {
                    Card(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(if (products.value.isEmpty()) "No products yet" else "Nothing here", style = MaterialTheme.typography.titleMedium)
                            Text(if (products.value.isEmpty()) "Add your first product with New. It starts as a draft; publish it when it's ready for customers." else "No ${filter?.label?.lowercase() ?: ""} products.")
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(shown, key = { it.id }) { p ->
                            ListCard(Icons.Rounded.Inventory2, seed = p.id.hashCode(), onClick = { vm.edit(p.id) }) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.draft.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        AssistChip(onClick = {}, label = { Text(p.status.label) })
                                    }
                                    Text(
                                        listOfNotNull(
                                            ProductCategoryIds.firstOrNull { it.first == p.draft.categoryId }?.second,
                                            p.draft.priceFromCents?.let { f -> p.draft.priceToCents?.let { t -> ProductRules.priceLabel(f, t) } },
                                            p.draft.availability.label,
                                            if (p.photoUrl != null) "Photo" else "No photo",
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditor(vm: ProductsViewModel, existing: StudioProduct?) {
    val context = LocalContext.current
    val busy by vm.busy.collectAsState()
    val problem by vm.problem.collectAsState()
    val d = existing?.draft
    var name by remember(existing?.id) { mutableStateOf(d?.name ?: "") }
    var category by remember(existing?.id) { mutableStateOf(d?.categoryId ?: "keychain") }
    var summary by remember(existing?.id) { mutableStateOf(d?.summary ?: "") }
    var description by remember(existing?.id) { mutableStateOf(d?.description ?: "") }
    var priceFrom by remember(existing?.id) { mutableStateOf(d?.priceFromCents?.let { cents(it) } ?: "") }
    var priceTo by remember(existing?.id) { mutableStateOf(d?.priceToCents?.let { cents(it) } ?: "") }
    var woods by remember(existing?.id) { mutableStateOf(d?.woods?.toSet() ?: setOf("birch")) }
    var dimensions by remember(existing?.id) { mutableStateOf(d?.dimensions ?: "") }
    var options by remember(existing?.id) { mutableStateOf(d?.customisations?.joinToString(", ") ?: "") }
    var days by remember(existing?.id) { mutableStateOf(d?.manufacturingDays?.toString() ?: "") }
    var availability by remember(existing?.id) { mutableStateOf(d?.availability ?: ProductAvailability.MadeToOrder) }
    var edition by remember(existing?.id) { mutableStateOf(d?.editionSize?.toString() ?: "") }
    var newPhoto by remember(existing?.id) { mutableStateOf<Uri?>(null) }
    var removePhoto by remember(existing?.id) { mutableStateOf(false) }
    var localProblem by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) { newPhoto = uri; removePhoto = false } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundBackButton(onClick = { vm.edit(null) }, label = "Back to products")
            Text(if (existing == null) "New product" else "Edit product", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            existing?.let { AssistChip(onClick = {}, label = { Text(it.status.label) }) }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Text("Category", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProductCategoryIds) { (id, label) -> FilterChip(selected = category == id, onClick = { category = id }, label = { Text(label) }, enabled = !busy) }
        }
        OutlinedTextField(summary, { summary = it }, label = { Text("Short description (up to 160)") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 3, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(priceFrom, { priceFrom = it }, label = { Text("Price from (€)") }, singleLine = true, modifier = Modifier.weight(1f), enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(priceTo, { priceTo = it }, label = { Text("Price to (€)") }, singleLine = true, modifier = Modifier.weight(1f), enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        Text("Available woods", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(WoodChoices) { w -> FilterChip(selected = w in woods, onClick = { woods = if (w in woods) woods - w else woods + w }, label = { Text(w.replaceFirstChar(Char::uppercase)) }, enabled = !busy) }
        }
        OutlinedTextField(dimensions, { dimensions = it }, label = { Text("Dimensions, like 6 x 3 cm") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(options, { options = it }, label = { Text("Customisation options, separated by commas") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
        OutlinedTextField(days, { days = it }, label = { Text("Manufacturing time (days, optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Text("Availability", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProductAvailability.entries.toList()) { a -> FilterChip(selected = availability == a, onClick = { availability = a }, label = { Text(a.label) }, enabled = !busy) }
        }
        if (availability == ProductAvailability.LimitedEdition) {
            OutlinedTextField(edition, { edition = it }, label = { Text("Edition size") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }

        Text("Photo", style = MaterialTheme.typography.labelLarge)
        val hasPhoto = (newPhoto != null) || (existing?.photoUrl != null && !removePhoto)
        Text(
            when { newPhoto != null -> "A new photo is chosen and will upload when you save."; hasPhoto -> "This product has a photo."; else -> "No photo yet." },
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !busy, onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(if (hasPhoto) "Change photo" else "Choose photo") }
            if (hasPhoto) OutlinedButton(enabled = !busy, onClick = { newPhoto = null; removePhoto = true }) { Text("Remove") }
        }

        (localProblem ?: problem)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (busy) CircularProgressIndicator(Modifier.semantics { contentDescription = "Saving" })

        Button(
            enabled = !busy, modifier = Modifier.fillMaxWidth(),
            onClick = {
                val from = OrdersRepository.parseEuros(priceFrom)
                val to = OrdersRepository.parseEuros(priceTo)
                val draft = ProductDraft(
                    name = name, categoryId = category, summary = summary, description = description,
                    priceFromCents = from, priceToCents = to, woods = WoodChoices.filter { it in woods },
                    dimensions = dimensions, customisations = options.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                    manufacturingDays = days.trim().toIntOrNull(), availability = availability,
                    editionSize = if (availability == ProductAvailability.LimitedEdition) edition.trim().toIntOrNull() else null,
                )
                localProblem = when {
                    priceFrom.isNotBlank() && from == null -> "Enter the lowest price like 3 or 4.50."
                    priceTo.isNotBlank() && to == null -> "Enter the highest price like 8 or 8.50."
                    days.isNotBlank() && days.trim().toIntOrNull() == null -> "Manufacturing time must be a whole number of days."
                    else -> null
                }
                if (localProblem == null) {
                    vm.save(context, existing, draft, newPhoto, if (removePhoto) null else existing?.photoUrl) { vm.edit(null) }
                }
            },
        ) { Text("Save") }

        if (existing != null) {
            Text("Visibility", style = MaterialTheme.typography.labelLarge)
            Text("Customers only see published products. Archived products stay on old orders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (existing.status) {
                    ProductStatus.Published -> OutlinedButton(enabled = !busy, onClick = { vm.setStatus(existing, ProductStatus.Draft) }) { Text("Unpublish") }
                    else -> FilledTonalButton(enabled = !busy, onClick = { vm.setStatus(existing, ProductStatus.Published) }) { Text("Publish") }
                }
                if (existing.status != ProductStatus.Archived) OutlinedButton(enabled = !busy, onClick = { vm.setStatus(existing, ProductStatus.Archived) }) { Text("Archive") }
            }
        }
    }
}

private fun cents(c: Long): String = if (c % 100 == 0L) "${c / 100}" else "${c / 100}.${(c % 100).toString().padStart(2, '0')}"
