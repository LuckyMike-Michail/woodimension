package com.woodimension.app

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.woodimension.app.data.model.DecorativePattern
import com.woodimension.app.data.model.Design
import com.woodimension.app.data.model.GiftCodes
import com.woodimension.app.data.model.GiftOffer
import com.woodimension.app.data.model.GiftOfferStatus
import com.woodimension.app.data.orders.CollectionCode
import com.woodimension.app.data.remote.DemoTransferService
import com.woodimension.app.data.remote.RemoteResult
import com.woodimension.app.ui.studio.DesignImageExporter
import com.woodimension.app.ui.studio.DesignSpecExporter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.Instant

class PassportsAndGiftingTest {

    // ---- Collection QR code -----------------------------------------------------------------

    /** Draws the code's squares into pixels and reads it back with a real QR reader. */
    private fun decode(text: String): String {
        val modules = CollectionCode.modules(text)
        val scale = 4
        val size = modules.size * scale
        val pixels = IntArray(size * size) { i ->
            val x = (i % size) / scale
            val y = (i / size) / scale
            if (modules[y][x]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(size, size, pixels)))).text
    }

    @Test
    fun qr_carriesThePickupSecretOnceThereIsOne() {
        val order = com.woodimension.app.data.model.Order(
            reference = "WDO-7F3K-92QD", designId = null, design = com.woodimension.app.data.model.Design(), productName = "Tag",
            stage = com.woodimension.app.data.model.OrderStage.ReadyForCollection, submittedAt = Instant.EPOCH,
        )
        assertEquals("WDO-7F3K-92QD", CollectionCode.contents(order))
        val withSecret = order.copy(pickupSecret = "K7P2M9QX")
        assertEquals("WDO-7F3K-92QD/K7P2M9QX", decode(CollectionCode.contents(withSecret)))
        assertEquals(com.woodimension.shared.PickupCode.Scanned("WDO-7F3K-92QD", "K7P2M9QX"), com.woodimension.shared.PickupCode.parse(decode(CollectionCode.contents(withSecret))))
    }

    @Test
    fun qr_scansBackToExactlyTheOrderReference() {
        assertEquals("WDO-7F3K-92QD", decode("WDO-7F3K-92QD"))
    }

    @Test
    fun qr_hasAQuietBorder() {
        val modules = CollectionCode.modules("WDO-7F3K-92QD")
        assertTrue(modules.first().none { it })
        assertTrue(modules.all { !it.first() && !it.last() })
    }

    // ---- Gift codes -------------------------------------------------------------------------

    @Test
    fun giftCodes_areTidiedAndChecked() {
        assertEquals("WDG-ABCD-EFGH", GiftCodes.normalise(" wdg abcd efgh "))
        assertEquals("WDG-ABCD-EFGH", GiftCodes.normalise("ABCDEFGH"))
        assertTrue(GiftCodes.isValid(GiftCodes.generate()))
        assertFalse(GiftCodes.isValid("WD-BK-7X92"))
        assertFalse(GiftCodes.isValid("WDG-ABC0-EFGH")) // 0 is never used
    }

    @Test
    fun giftShareText_holdsTheCodeButNoPrivateCode() {
        val text = GiftCodes.shareText(GiftOffer("WDG-ABCD-EFGH", "WDS-2026-BK-00142", Instant.now()), "Engraved Bookmark")
        assertTrue(text.contains("WDG-ABCD-EFGH"))
        assertFalse(text.contains("WD-BK-"))
    }

    // ---- Gift versions of shares ------------------------------------------------------------

    private val design = Design(name = "Mum's coaster", text = "Love you", pattern = DecorativePattern.Leaves, reference = "WDD-ABCD-EFGH")

    @Test
    fun giftVersions_leaveOutPriceReferenceAndTechnicalDetails() {
        val text = DesignSpecExporter.toGiftSummary(design)
        val caption = DesignImageExporter.caption(design, gift = true).joinToString("\n")
        for (shared in listOf(text, caption)) {
            assertFalse(shared, shared.contains("€"))
            assertFalse(shared, shared.contains("WDD-"))
            assertFalse(shared, shared.contains("{"))
            assertTrue(shared, shared.contains("Love you"))
        }
        assertTrue(text.startsWith("Made for you"))
        // The normal version keeps the reference.
        assertTrue(DesignImageExporter.caption(design).any { it.contains("WDD-ABCD-EFGH") })
    }

    // ---- Demo gifting service ---------------------------------------------------------------

    @Test
    fun demoTransfer_offerAcceptCancel(): Unit = runBlocking {
        val dir = Files.createTempDirectory("gifts").toFile()
        val service = DemoTransferService(dir)
        val offer = (service.offer("WDS-2026-BK-00142", "WD-BK-7X92") as RemoteResult.Success).value
        assertTrue(GiftCodes.isValid(offer.code))
        assertEquals(GiftOfferStatus.Waiting, (service.status(offer.code) as RemoteResult.Success).value)
        // Your own code can't be received on your own phone.
        assertTrue(service.receive(offer.code) is RemoteResult.Rejected)
        service.simulateAccept(offer.code)
        assertEquals(GiftOfferStatus.Accepted, (service.status(offer.code) as RemoteResult.Success).value)
        // An accepted code can't be accepted again.
        assertTrue(service.simulateAccept(offer.code) is RemoteResult.Rejected)

        val second = (service.offer("WDS-2026-KC-00388", "WD-KC-4M21") as RemoteResult.Success).value
        service.cancel(second.code)
        assertEquals(GiftOfferStatus.Cancelled, (service.status(second.code) as RemoteResult.Success).value)
        dir.deleteRecursively()
    }

    @Test
    fun demoTransfer_sampleCodeGivesANewPrivateCode(): Unit = runBlocking {
        val dir = Files.createTempDirectory("gifts").toFile()
        val gift = (DemoTransferService(dir).receive(DemoTransferService.SAMPLE_GIFT_CODE) as RemoteResult.Success).value
        assertTrue(gift.registrationCode.matches(Regex("^WD-[A-Z]{2}-[A-Z0-9]{4}$")))
        assertTrue(gift.record.serialNumber.startsWith("WDS-"))
        dir.deleteRecursively()
    }
}
