package com.woodimension.app.data.cloud

import com.woodimension.app.data.model.CatalogProduct
import com.woodimension.app.data.model.ProductAvailability
import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import com.woodimension.shared.ProductRules

/**
 * Turns a product Woodimension published online (backend/firestore.rules, `products`) into the app's own
 * [CatalogProduct]. Pure, so it's unit tested on the JVM. A product the app can't understand (unknown category,
 * no name or price) is skipped rather than guessed.
 */
object CloudProductMapper {
    fun product(id: String, data: Map<String, Any?>): CatalogProduct? {
        if (data["status"] != "published") return null
        val category = ProductCategory.entries.firstOrNull { it.id == data["categoryId"] } ?: return null
        val name = (data["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val from = (data["priceFromCents"] as? Number)?.toLong() ?: return null
        val to = (data["priceToCents"] as? Number)?.toLong() ?: return null
        if (from <= 0 || to < from) return null
        val summary = (data["summary"] as? String)?.trim().orEmpty()
        val description = (data["description"] as? String)?.trim().orEmpty()
        val woods = (data["woods"] as? List<*>).orEmpty().filterIsInstance<String>().mapNotNull { w -> WoodType.entries.firstOrNull { it.id == w } }
        return CatalogProduct(
            id = id,
            category = category,
            name = name,
            tagline = summary.ifEmpty { description.lineSequence().firstOrNull().orEmpty() },
            description = description.ifEmpty { summary },
            personalisationOptions = (data["customisations"] as? List<*>).orEmpty().filterIsInstance<String>().filter { it.isNotBlank() },
            woods = woods.ifEmpty { listOf(WoodType.Birch) },
            featured = false,
            dimensions = (data["dimensions"] as? String)?.trim()?.takeIf { it.isNotEmpty() },
            availability = when (data["availability"]) {
                "limited_edition" -> ProductAvailability.LimitedEdition
                "sold_out" -> ProductAvailability.SoldOut
                else -> ProductAvailability.MadeToOrder
            },
            customPriceLabel = ProductRules.priceLabel(from, to) + category.priceSuffix,
            customStartingPriceLabel = "From " + ProductRules.priceLabel(from, from) + category.priceSuffix,
        )
    }
}
