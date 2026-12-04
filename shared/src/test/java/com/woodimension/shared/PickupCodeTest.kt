package com.woodimension.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupCodeTest {
    @Test
    fun aCodeHoldsTheReferenceAndTheSecret() {
        assertEquals("WDO-AB12-CD34/K7P2M9QX", PickupCode.format("WDO-AB12-CD34", "K7P2M9QX"))
        assertEquals("WDO-AB12-CD34", PickupCode.format("WDO-AB12-CD34", null))
        assertEquals("WDO-AB12-CD34", PickupCode.format("WDO-AB12-CD34", "bad"))
    }

    @Test
    fun scansAndTypedCodesAreRead() {
        assertEquals(PickupCode.Scanned("WDO-AB12-CD34", "K7P2M9QX"), PickupCode.parse("WDO-AB12-CD34/K7P2M9QX"))
        assertEquals(PickupCode.Scanned("WDO-AB12-CD34", null), PickupCode.parse(" wdo-ab12-cd34 "))
        assertEquals(PickupCode.Scanned("WDO-AB12-CD34", "K7P2M9QX"), PickupCode.parse("wdo-ab12-cd34/k7p2 m9qx"))
    }

    @Test
    fun anythingElseIsNotAPickupCode() {
        assertNull(PickupCode.parse("https://example.com"))
        assertNull(PickupCode.parse("WDO-AB12-CD34/SECRET"))
        assertNull(PickupCode.parse("WD-BK-RBAF"))
        assertNull(PickupCode.parse(""))
    }

    @Test
    fun secretsUseOnlyUnmistakableCharacters() {
        val r = java.util.Random(7)
        repeat(200) { assertTrue(PickupCode.isSecret(PickupCode.newSecret(r))) }
    }
}
