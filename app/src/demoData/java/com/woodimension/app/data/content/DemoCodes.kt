package com.woodimension.app.data.content

import com.woodimension.app.data.model.ProductCategory
import com.woodimension.app.data.model.WoodType
import java.time.LocalDate

/**
 * DEMONSTRATION ONLY.
 *
 * These codes let the registration flow be tested without a server. They are not real
 * certificates. This file lives in `src/demoData` and is compiled only into the **debug** and
 * **demo** builds; the **release** build gets an empty version from `src/release`, so these
 * codes never ship to real users. Real registration codes must never be stored or validated
 * inside the app.
 */
object DemoCodes {
    val records: Map<String, CertificateRecord> = listOf(
        CertificateRecord(
            "WD-BK-7X92", "Engraved Bookmark · Forest Path", ProductCategory.Bookmark,
            "WDM-BK-02", WoodType.Birch, LocalDate.of(2026, 10, 14), "\"Keep reading, Aoife\" with fern border",
            serialNumber = "WDS-2026-BK-00142",
        ),
        CertificateRecord(
            "WD-KC-4M21", "Personalised Keychain · Hexagon", ProductCategory.Keychain,
            "WDM-KC-05", WoodType.Birch, LocalDate.of(2026, 9, 30), "Initials \"SM\" with star border",
            serialNumber = "WDS-2026-KC-00388",
        ),
        CertificateRecord(
            "WD-PS-8Q35", "Wooden Phone Stand · Classic", ProductCategory.PhoneStand,
            "WDM-PS-01", WoodType.Birch, LocalDate.of(2026, 8, 22), "Engraved name \"Ciarán\"",
            serialNumber = "WDS-2026-PS-00057",
        ),
        CertificateRecord(
            "WD-CO-2L67", "Coaster Set · Leaves", ProductCategory.Coaster,
            "WDM-CO-03", WoodType.Birch, null, "Set of four, leaf pattern",
            serialNumber = "WDS-2026-CO-00211",
        ),
        CertificateRecord(
            "WD-XO-5T18", "Christmas Ornament · Snowflake", ProductCategory.ChristmasOrnament,
            "WDM-XO-07", WoodType.Birch, LocalDate.of(2026, 11, 10), "\"Baby's first Christmas 2026\"",
            serialNumber = "WDS-2026-XO-00019",
        ),
        CertificateRecord(
            "WD-WA-9R03", "Layered 3D Wall Art · Mountain Lake", ProductCategory.WallArt,
            "WDM-WA-01", WoodType.Birch, LocalDate.of(2026, 7, 5), "Four layers, custom sky",
            serialNumber = "WDS-2026-WA-00008",
        ),
        CertificateRecord(
            "WD-NS-3H44", "Name Stand · Rounded", ProductCategory.NameStand,
            "WDM-NS-02", WoodType.Birch, LocalDate.of(2026, 10, 1), "\"Dr. Murphy\"",
            serialNumber = "WDS-2026-NS-00093",
        ),
        CertificateRecord(
            "WD-GD-6P70", "Gaming Desk Decoration · Pixel Controller", ProductCategory.GamingDecor,
            "WDM-GD-04", WoodType.Birch, LocalDate.of(2026, 9, 12), "Gamertag \"WoodWizard\"",
            serialNumber = "WDS-2026-GD-00126",
        ),
        CertificateRecord(
            "WD-DO-7C55", "Desk Organiser · Three Bay", ProductCategory.DeskOrganiser,
            "WDM-DO-01", WoodType.Birch, LocalDate.of(2026, 10, 20), "",
            serialNumber = "WDS-2026-DO-00031",
        ),
    ).associateBy { it.code }

    /**
     * Sample codes that act as if someone else already redeemed them, so the "already
     * registered elsewhere" message can be tested. A real server decides this.
     */
    val claimedElsewhere: Set<String> = setOf("WD-KC-9Z13")

    val codes: List<String> get() = records.keys.toList()
}
