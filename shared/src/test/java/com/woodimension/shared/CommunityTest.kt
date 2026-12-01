package com.woodimension.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityTest {
    private val news = NewsDraft("New walnut range", "Update", "We now offer walnut.", "Details...")

    @Test fun aCompleteNewsPostIsValid() = assertEquals(CommunityCheck.Valid, NewsRules.check(news))
    @Test fun newsNeedsEachPart() {
        assertTrue(NewsRules.check(news.copy(title = "Hi")) is CommunityCheck.Invalid)
        assertTrue(NewsRules.check(news.copy(tag = " ")) is CommunityCheck.Invalid)
        assertTrue(NewsRules.check(news.copy(summary = "")) is CommunityCheck.Invalid)
        assertTrue(NewsRules.check(news.copy(body = "")) is CommunityCheck.Invalid)
        assertTrue(NewsRules.check(news.copy(summary = "x".repeat(161))) is CommunityCheck.Invalid)
    }

    private val poll = PollDraft("Next wood?", "", "Material", listOf("Oak", "Walnut"), 2_000, false)

    @Test fun aCompletePollIsValid() = assertEquals(CommunityCheck.Valid, PollRules.check(poll, 1_000))
    @Test fun pollsNeedTwoDistinctOptionsAndAFutureClose() {
        assertTrue(PollRules.check(poll.copy(options = listOf("Oak")), 1_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll.copy(options = listOf("Oak", "oak")), 1_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll.copy(options = listOf("Oak", " ")), 1_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll.copy(options = List(7) { "o$it" }), 1_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll.copy(closesAtEpochMillis = null), 1_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll, 3_000) is CommunityCheck.Invalid)
        assertTrue(PollRules.check(poll.copy(topic = "Nonsense"), 1_000) is CommunityCheck.Invalid)
    }
    @Test fun optionIdsAreStableAndUnique() {
        assertEquals(listOf("dark-walnut", "oak", "oak-2", "option"), PollRules.optionIds(listOf("Dark walnut!", "Oak", "oak", "???")))
    }
}
