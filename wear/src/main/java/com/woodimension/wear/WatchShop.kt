package com.woodimension.wear

import com.woodimension.app.data.model.ProductCategory
import com.woodimension.shared.watch.WatchProduct
import com.woodimension.shared.watch.WatchProductGroup
import kotlinx.coroutines.flow.MutableStateFlow

/** Price ranges in the Shop's filter, by a product's starting price in euro (the phone's PriceBand). */
enum class WatchPriceBand(val label: String, val range: IntRange) {
    Under5("Under €5", 0..4),
    From5To10("€5 to €10", 5..10),
    From11To20("€11 to €20", 11..20),
    Over20("Over €20", 21..Int.MAX_VALUE),
}

enum class WatchShopSort(val label: String) {
    Featured("Featured first"),
    PriceLow("Price: low to high"),
    PriceHigh("Price: high to low"),
    Name("Name: A to Z"),
}

/** Desk pieces, grouped as one "Desk decor" shortcut on Home (as on the phone). */
val DeskDecorIds: Set<String> = setOf(
    ProductCategory.GamingDecor.id, ProductCategory.DeskOrganiser.id, ProductCategory.PhoneStand.id, ProductCategory.NameStand.id,
)

/** "Keychain" for "keychain"; the id itself for a category this watch doesn't know yet. */
fun categoryName(id: String): String = ProductCategory.fromId(id)?.shortName ?: id.replace('_', ' ').replaceFirstChar { it.uppercase() }

/** One removable choice under the Shop's Filter button. */
data class FilterChip(val label: String, val remove: (WatchShopFilter) -> WatchShopFilter)

/**
 * What the watch's Shop shows: the phone Shop's filter. An empty set means "any". Within one kind (two woods, say) a
 * product needs to match one of them; across kinds it has to match all.
 */
data class WatchShopFilter(
    val categories: Set<String> = emptySet(),
    val prices: Set<WatchPriceBand> = emptySet(),
    val woods: Set<String> = emptySet(),
    val availability: Set<WatchProductGroup> = emptySet(),
    val sort: WatchShopSort = WatchShopSort.Featured,
) {
    /** How many choices narrow the list (the badge on the Filter button). Sorting doesn't count. */
    val activeCount: Int get() = categories.size + prices.size + woods.size + availability.size

    fun matches(p: WatchProduct): Boolean =
        (categories.isEmpty() || p.category in categories) &&
            (prices.isEmpty() || prices.any { p.startingPrice in it.range }) &&
            (woods.isEmpty() || p.woods.any { it in woods }) &&
            (availability.isEmpty() || p.group in availability)

    fun apply(products: List<WatchProduct>): List<WatchProduct> {
        val shown = products.filter(::matches)
        return when (sort) {
            WatchShopSort.Featured -> shown.sortedWith(compareBy({ !it.featured }, { it.group.ordinal }))
            WatchShopSort.PriceLow -> shown.sortedBy { it.startingPrice }
            WatchShopSort.PriceHigh -> shown.sortedByDescending { it.startingPrice }
            WatchShopSort.Name -> shown.sortedBy { it.name.lowercase() }
        }
    }

    /** The choices in use, each with how to take it away. */
    fun chips(): List<FilterChip> =
        categories.map { c -> FilterChip(categoryName(c)) { f -> f.copy(categories = f.categories - c) } } +
            prices.map { b -> FilterChip(b.label) { f -> f.copy(prices = f.prices - b) } } +
            woods.map { w -> FilterChip(w) { f -> f.copy(woods = f.woods - w) } } +
            availability.map { a -> FilterChip(a.label) { f -> f.copy(availability = f.availability - a) } }

    fun cleared(): WatchShopFilter = WatchShopFilter(sort = sort)
}

/** The Shop's filter while the app is open (shared by the Shop tab, its Filter page and Home's shortcuts). */
object ShopFilterState {
    val filter = MutableStateFlow(WatchShopFilter())

    /** Home's shortcuts and the seasonal banner: the Shop showing only [categories] (everything when empty). */
    fun showOnly(categories: Set<String>) {
        filter.value = WatchShopFilter(categories = categories)
    }
}
