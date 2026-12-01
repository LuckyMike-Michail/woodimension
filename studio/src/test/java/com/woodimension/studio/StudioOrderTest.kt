package com.woodimension.studio

import com.woodimension.shared.OrderStatus
import com.woodimension.studio.data.OrdersRepository
import com.woodimension.studio.data.StudioOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class StudioOrderTest {
    private val sample = mapOf(
        "reference" to "WDO-AB12-CD34", "status" to "under_review", "ownerUid" to "abcdef123456",
        "productName" to "Keychain: My tag", "instructions" to "Centre it.", "priceCents" to 650L, "currency" to "EUR",
        "design" to mapOf(
            "name" to "My tag", "product" to "keychain", "wood" to "birch", "shape" to "rounded_tag", "pattern" to "none",
            "engraving" to mapOf("text" to "MIKE", "font" to "classic_serif", "size" to "m", "depth" to "medium"),
        ),
    )

    @Test
    fun datesAreWrittenDayFirstAndStoredYearFirst() {
        assertEquals("2026-12-12", OrdersRepository.parseIrishDate("12-12-2026"))
        assertEquals("2026-03-05", OrdersRepository.parseIrishDate("5-3-2026"))
        assertEquals("2026-03-05", OrdersRepository.parseIrishDate(" 05/03/2026 "))
        assertEquals("2026-03-05", OrdersRepository.parseIrishDate("05.03.2026"))
        assertEquals("2028-02-29", OrdersRepository.parseIrishDate("29-02-2028"))
        assertEquals("a year-first date is still understood", "2026-12-12", OrdersRepository.parseIrishDate("2026-12-12"))
        assertNull("no 13th month", OrdersRepository.parseIrishDate("12-13-2026"))
        assertNull("not a leap year", OrdersRepository.parseIrishDate("29-02-2026"))
        assertNull(OrdersRepository.parseIrishDate("32-01-2026"))
        assertNull(OrdersRepository.parseIrishDate("12-12-26"))
        assertNull(OrdersRepository.parseIrishDate("tomorrow"))
        assertEquals("12-12-2026", OrdersRepository.showIrishDate("2026-12-12"))
        assertEquals("anything else is left alone", "soon", OrdersRepository.showIrishDate("soon"))
    }

    @Test
    fun theTitleNeverRepeatsTheDesignName() {
        val order = StudioOrder.fromMap("WDO-AB12-CD34", sample) { Instant.EPOCH }
        assertEquals("Keychain: My tag", order.copy(productName = "Keychain: My tag").displayTitle)
        assertEquals("Keychain: My tag", order.copy(productName = "Keychain").displayTitle)
    }

    @Test
    fun readsAnOrderFromTheBackendShape() {
        val order = StudioOrder.fromMap("WDO-AB12-CD34", sample) { Instant.EPOCH }
        assertEquals(OrderStatus.UnderReview, order.status)
        assertEquals("MIKE", order.designText)
        assertEquals("My tag", order.designName)
        assertEquals("€6.50", order.priceLabel)
        assertEquals("3456", order.customerTag)
        assertEquals("Rounded tag", order.designDetails.first { it.first == "Shape" }.second)
        assertEquals("Classic serif", order.designDetails.first { it.first == "Font" }.second)
    }

    @Test
    fun anUnknownStatusIsKeptAsIsNeverGuessed() {
        val order = StudioOrder.fromMap("x", sample + ("status" to "teleporting")) { null }
        assertNull(order.status)
        assertEquals("teleporting", order.statusId)
    }

    @Test
    fun missingFieldsFallBackToSafeText() {
        val order = StudioOrder.fromMap("WDO-ZZ99-ZZ99", mapOf("status" to "submitted")) { null }
        assertEquals("WDO-ZZ99-ZZ99", order.reference)
        assertEquals("Untitled design", order.designName)
        assertNull(order.priceLabel)
    }

    @Test
    fun parsesEurosToWholeCentsAndRefusesNonsense() {
        assertEquals(650L, OrdersRepository.parseEuros("6.50"))
        assertEquals(650L, OrdersRepository.parseEuros("6,5"))
        assertEquals(1200L, OrdersRepository.parseEuros(" 12 "))
        assertNull(OrdersRepository.parseEuros(""))
        assertNull(OrdersRepository.parseEuros("0"))
        assertNull(OrdersRepository.parseEuros("-3"))
        assertNull(OrdersRepository.parseEuros("6.505"))
        assertNull(OrdersRepository.parseEuros("abc"))
        assertNull(OrdersRepository.parseEuros("1e3"))
    }
}
