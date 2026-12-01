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

class SupportRulesTest {
    @Test fun aFilledInMessageIsValid() = assertEquals(CommunityCheck.Valid, SupportRules.check("About my order", "Hello"))
    @Test fun aReplyNeedsNoSubject() = assertEquals(CommunityCheck.Valid, SupportRules.check(null, "Thanks!"))
    @Test fun emptyOrHugeTextIsRefused() {
        assertTrue(SupportRules.check("Hi there", "   ") is CommunityCheck.Invalid)
        assertTrue(SupportRules.check("Hi there", "x".repeat(2001)) is CommunityCheck.Invalid)
    }
    @Test fun aNewConversationNeedsAnOrdinarySubject() {
        assertTrue(SupportRules.check("x", "Hello") is CommunityCheck.Invalid)
        assertTrue(SupportRules.check("s".repeat(141), "Hello") is CommunityCheck.Invalid)
    }
    @Test fun kindsRoundTripAndUnknownBecomesOther() {
        SupportKind.entries.forEach { assertEquals(it, SupportKind.fromId(it.id)) }
        assertEquals(SupportKind.Other, SupportKind.fromId("spam"))
        assertEquals(SupportKind.Other, SupportKind.fromId(null))
    }
}
