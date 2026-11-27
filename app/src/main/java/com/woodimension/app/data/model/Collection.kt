package com.woodimension.app.data.model

import com.woodimension.app.data.content.CareContent
import java.time.Instant
import java.time.LocalDate

/** Where a registration was verified. Production registrations should come from [Server]. */
enum class VerificationSource(val id: String, val label: String) {
    // Checked against sample data on the phone: never described as secure verification.
    DemoLocal("demo-local", "Demonstration code, checked on this device only (not a secure verification)"),
    Server("server", "Verified by Woodimension");

    companion object {
        fun fromId(id: String): VerificationSource = entries.firstOrNull { it.id == id } ?: DemoLocal
    }
}

/** Virtual shelves used to organise the collection (powers the Curator achievement). */
enum class Shelf(val id: String, val label: String) {
    Desk("desk", "Desk"),
    Display("display", "Display shelf"),
    Gifts("gifts", "Gifts"),
    EverydayCarry("everyday", "Everyday carry");

    companion object {
        fun fromId(id: String?): Shelf? = entries.firstOrNull { it.id == id }
    }
}

/** A physical product the user has registered with its certificate code. */
data class RegisteredProduct(
    val id: Long,
    val registrationCode: String,
    val productName: String,
    val category: ProductCategory,
    val modelNumber: String,
    val woodType: WoodType,
    val manufacturingDate: LocalDate?,
    val registeredAt: Instant,
    val personalisation: String,
    val shelf: Shelf?,
    val isFavourite: Boolean,
    val verificationSource: VerificationSource,
) {
    val careInstructions: List<String> get() = CareContent.instructionsFor(category, woodType)
    val passport: ProductPassport get() = ProductPassport.from(this)
    val isDemo: Boolean get() = verificationSource == VerificationSource.DemoLocal
}

/**
 * Digital product passport: a structured record of what the product is made of,
 * how to look after it, and what to do with it at end of life.
 */
data class ProductPassport(
    val passportId: String,
    val material: String,
    val finish: String,
    val maker: String,
    val manufactured: String,
    val careSummary: String,
    val repair: String,
    val endOfLife: String,
    val verification: String,
) {
    companion object {
        fun from(product: RegisteredProduct): ProductPassport = ProductPassport(
            passportId = "DPP-" + product.registrationCode.removePrefix("WD-"),
            material = "${product.woodType.displayName} wood, laser cut and engraved",
            finish = "Natural, unvarnished surface",
            maker = "Woodimension workshop",
            manufactured = product.manufacturingDate?.toString() ?: "Not recorded on certificate",
            careSummary = "Keep dry, dust with a soft cloth, avoid direct heat and soaking.",
            repair = "Small marks can be eased with very fine sandpaper along the grain. Contact Woodimension for engraving repairs.",
            endOfLife = "Untreated wood can go in garden or wood waste where your local council accepts it. Remove metal parts (key rings, hooks) first.",
            verification = product.verificationSource.label,
        )
    }
}
