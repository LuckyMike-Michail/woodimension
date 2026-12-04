package com.woodimension.studio

import com.woodimension.studio.ui.OverviewCard
import com.woodimension.studio.ui.OverviewCardSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverviewLayoutTest {
    @Test
    fun aFreshStudioShowsTheStandardOverview() {
        val cards = OverviewCard.decode(null)
        assertEquals(OverviewCard.entries.toList(), cards.map { it.card })
        assertTrue(cards.first { it.card == OverviewCard.Orders }.shown)
        assertFalse(cards.first { it.card == OverviewCard.Analytics }.shown)
    }

    @Test
    fun aCustomisedOverviewKeepsItsOrderAndChoices() {
        val mine = listOf(OverviewCardSetting(OverviewCard.Analytics, true), OverviewCardSetting(OverviewCard.Orders, false)) +
            OverviewCard.entries.filter { it != OverviewCard.Analytics && it != OverviewCard.Orders }.map { OverviewCardSetting(it, true) }
        assertEquals(mine, OverviewCard.decode(OverviewCard.encode(mine)))
    }

    @Test
    fun unknownCardsAreDroppedAndNewOnesAdded() {
        val cards = OverviewCard.decode("Analytics:1,Weather:1")
        assertEquals(OverviewCard.Analytics, cards.first().card)
        assertEquals(OverviewCard.entries.size, cards.size)
    }
}
