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

/**
 * A physical product the user has registered with its certificate code.
 *
 * Two different numbers:
 * - [registrationCode] is PRIVATE and single-use: printed on the certificate, it proves
 *   ownership once. It stays on this phone and is never shown on shareable images.
 * - [serialNumber] is PUBLIC: it identifies the piece (like a serial on a watch) and is safe
 *   to show on the passport and share.
 */
data class RegisteredProduct(
    val id: Long,
    val registrationCode: String,
    /** Public serial number, e.g. "WDS-2026-BK-00142". Empty for pieces registered before 0.2.5. */
    val serialNumber: String = "",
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
    /** When care reminders were switched on for this piece; null = off. */
    val careReminderSince: Instant? = null,
    val careLastDone: Instant? = null,
    val careLastNotified: Instant? = null,
    val careDoneCount: Int = 0,
) {
    val careRemindersOn: Boolean get() = careReminderSince != null
    val careInstructions: List<String> get() = CareContent.instructionsFor(category, woodType)
    val passport: ProductPassport get() = ProductPassport.from(this)
    val isDemo: Boolean get() = verificationSource == VerificationSource.DemoLocal
    val isPersonalised: Boolean get() = personalisation.isNotBlank()
    /** The serial, or a placeholder for pieces registered before serials were recorded. */
    val serialLabel: String get() = serialNumber.ifBlank { "Not on record" }
}

/**
 * Woodimension Passport: the digital certificate of a registered piece. Everything here is
 * safe to share: it uses the public serial number, never the private registration code.
 */
data class ProductPassport(
    /** Public ID shown on the passport, from the serial number (never the registration code). */
    val passportId: String,
    val serialNumber: String,
    val productName: String,
    val material: String,
    val finish: String,
    val maker: String,
    val manufactured: String,
    /** Collection or edition, from the official collections. */
    val edition: String,
    val personalisation: String,
    val careSummary: String,
    val repair: String,
    val endOfLife: String,
    val verification: String,
    /** True only when Woodimension's server verified the registration. */
    val isVerified: Boolean,
) {
    companion object {
        fun from(product: RegisteredProduct): ProductPassport = ProductPassport(
            passportId = if (product.serialNumber.isNotBlank()) "WDP-" + product.serialNumber.removePrefix("WDS-") else "WDP-LOCAL-${product.id}",
            serialNumber = product.serialLabel,
            productName = product.productName,
            material = "${product.woodType.displayName} wood, laser cut and engraved",
            finish = "Natural, unvarnished surface",
            maker = "Woodimension workshop",
            manufactured = product.manufacturingDate?.toString() ?: "Not recorded on certificate",
            edition = ProductCollections.forCategory(product.category)?.edition ?: "Woodimension Original",
            personalisation = product.personalisation.ifBlank { "None" },
            careSummary = "Keep dry, dust with a soft cloth, avoid direct heat and soaking.",
            repair = "Small marks can be eased with very fine sandpaper along the grain. Contact Woodimension for engraving repairs.",
            endOfLife = "Untreated wood can go in garden or wood waste where your local council accepts it. Remove metal parts (key rings, hooks) first.",
            verification = product.verificationSource.label,
            isVerified = product.verificationSource == VerificationSource.Server,
        )
    }
}
