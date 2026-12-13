package com.woodimension.shared.watch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchSyncTest {
    @Test
    fun `open on phone links go both ways and refuse anything else`() {
        assertEquals(OpenOnPhone.Product("engraved-bookmark"), WatchLink.parseOpen(WatchLink.productLink("engraved-bookmark")))
        assertEquals(OpenOnPhone.Product("aB3_x-Y9"), WatchLink.parseOpen(WatchLink.productLink("aB3_x-Y9")))
        assertEquals(OpenOnPhone.Design(42), WatchLink.parseOpen(WatchLink.designLink(42)))
        listOf(
            null, "", "woodimension://open/", "woodimension://open/product/", "woodimension://open/design/0",
            "woodimension://open/design/-3", "woodimension://open/design/abc", "woodimension://open/product/a/b",
            "woodimension://open/product/bad id", "woodimension://open/order/7", "woodimension://passport/WDS-2026-BK-00001",
            "https://open/product/x", "woodimension://open/product/" + "x".repeat(65),
        ).forEach { assertNull(it, WatchLink.parseOpen(it)) }
    }

    @Test
    fun `a design keeps its number on the way to the watch`() {
        val copy = WatchSnapshot(sentAt = 1, designs = listOf(WatchDesign("Tag", "keychain", 5, true, null, id = 17)))
        assertEquals(17L, WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(copy))!!.designs.single().id)
    }

    @Test
    fun `a copy in a newer format is recognised, not read`() {
        val newer = """{"v":${WatchSnapshot.VERSION + 1},"sentAt":1}""".toByteArray()
        assertNull(WatchSnapshotCodec.decode(newer))
        assertTrue(WatchSnapshotCodec.isNewer(newer))
        assertFalse(WatchSnapshotCodec.isNewer(WatchSnapshotCodec.encode(snapshot)))
        assertFalse(WatchSnapshotCodec.isNewer("not json".toByteArray()))
        assertFalse(WatchSnapshotCodec.isNewer(null))
    }

    private val snapshot = WatchSnapshot(
        sentAt = 1_000,
        orders = listOf(
            WatchOrder("WDO-AAAA-1111", "Keychain: My tag", "Laser engraving or cutting", 5, 9, WatchOrderGroup.Active, updatedAt = 10),
            WatchOrder("WDO-BBBB-2222", "Bookmark", "Ready for collection", 8, 9, WatchOrderGroup.Ready, "Come by after 3", "WDO-BBBB-2222", updatedAt = 5),
            WatchOrder("WDO-CCCC-3333", "Coaster", "Collected and completed", 9, 9, WatchOrderGroup.Done, updatedAt = 20),
        ),
        pieces = listOf(WatchPiece("Birch bookmark", "Bookmark", "Birch", "WDS-2026-BK-00001", "2026-11-30", 99, "MIKE", favourite = true)),
        news = listOf(WatchNews("Spruce is coming", "Woods", "A new wood, soon.")),
        updates = listOf("Woodimension 0.9.0 is out."),
        demo = true,
        appearance = WatchAppearance("Custom", 0xFFB5651D.toInt(), 0xFF3D6B35.toInt(), 1.15f, bold = true, highContrast = false, reduceMotion = true, haptics = false,
            animationStrength = 8, motionStyle = "Liquid", pageTransition = "CardSwipe", font = "Serif", borders = true, borderLevel = 3,
            highlight = 4, performance = "Performance"),
    )

    @Test
    fun aCopySurvivesTheTripExactly() {
        assertEquals(snapshot, WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(snapshot)))
    }

    @Test
    fun unreadableCopiesAreIgnored() {
        assertNull(WatchSnapshotCodec.decode(null))
        assertNull(WatchSnapshotCodec.decode("not json".toByteArray()))
        assertNull(WatchSnapshotCodec.decode("""{"v":99,"sentAt":1}""".toByteArray()))
        val odd = WatchSnapshotCodec.decode("""{"v":1,"sentAt":1,"orders":[{"ref":"","group":"Active"},{"ref":"WDO-X","group":"Flying"}],"pieces":[{}],"news":[3]}""".toByteArray())!!
        assertTrue(odd.orders.isEmpty() && odd.pieces.isEmpty() && odd.news.isEmpty())
    }

    @Test
    fun aCopyStaysSmall() {
        val big = WatchSnapshot(
            sentAt = 1,
            orders = List(100) { WatchOrder("WDO-$it", "x".repeat(2000), "s", 1, 9, WatchOrderGroup.Active, "m".repeat(2000)) },
            pieces = List(500) { WatchPiece("p".repeat(1000), "k", "w", "WDS-2026-BK-$it", personalisation = "z".repeat(1000)) },
            news = List(50) { WatchNews("t", "g", "n".repeat(5000)) },
        )
        val bytes = WatchSnapshotCodec.encode(big)
        assertTrue("${bytes.size} bytes", bytes.size < 90_000)
        val back = WatchSnapshotCodec.decode(bytes)!!
        assertEquals(WatchSnapshot.MAX_ORDERS, back.orders.size)
        assertEquals(WatchSnapshot.MAX_TEXT, back.orders[0].name.length)
    }

    @Test
    fun theTileShowsReadyFirstThenTheLatestOrderStillGoing() {
        assertEquals("WDO-BBBB-2222", snapshot.headline?.reference)
        assertEquals("WDO-AAAA-1111", snapshot.copy(orders = snapshot.orders.filter { it.group != WatchOrderGroup.Ready }).headline?.reference)
        assertNull(snapshot.copy(orders = snapshot.orders.filter { it.group == WatchOrderGroup.Done }).headline)
    }

    @Test
    fun theRightCodePairs() {
        val d = PairingRules.check("123456", "123456", shownAt = 0, wrongTries = 0, alreadyPairedWith = null, from = "phone", now = 1_000)
        assertEquals(PairAnswer.Ok, d.answer)
    }

    @Test
    fun wrongCodesAreCountedAndTheCodeIsReplacedAfterFive() {
        var tries = 0
        repeat(4) {
            val d = PairingRules.check("000000", "123456", 0, tries, null, "phone", 1_000)
            assertEquals(PairAnswer.Wrong, d.answer)
            tries = d.wrongTries
        }
        assertEquals(PairAnswer.NewCode, PairingRules.check("000000", "123456", 0, tries, null, "phone", 1_000).answer)
    }

    @Test
    fun oldCodesAndOtherPhonesAreRefused() {
        assertEquals(PairAnswer.NewCode, PairingRules.check("123456", "123456", 0, 0, null, "phone", PairingRules.CODE_LIFETIME_MILLIS + 1).answer)
        assertEquals(PairAnswer.NewCode, PairingRules.check("123456", null, 0, 0, null, "phone", 1).answer)
        assertEquals(PairAnswer.Taken, PairingRules.check("123456", "123456", 0, 0, "other phone", "phone", 1).answer)
        // The same phone pairing again (e.g. after reinstalling) is fine.
        assertEquals(PairAnswer.Ok, PairingRules.check("123456", "123456", 0, 0, "phone", "phone", 1).answer)
    }

    @Test
    fun codesAreSixDigits() {
        val code = PairingRules.newCode(java.util.Random(1))
        assertTrue(WatchLink.isCodeShaped(code))
        assertEquals("123456", WatchLink.cleanCode("12 34-56 7"))
        assertFalse(WatchLink.isCodeShaped("12345a"))
        assertEquals("123 456", WatchLink.spaced("123456"))
        assertEquals(PairAnswer.Ok, PairAnswer.from("Ok".toByteArray()))
        assertNull(PairAnswer.from("maybe".toByteArray()))
    }

    @Test
    fun olderPhonesSendNoAppearance() {
        val back = WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(snapshot.copy(appearance = null)))!!
        assertNull(back.appearance)
    }

    @Test
    fun anAppearanceFromAnOlderPhoneGetsTheDefaults() {
        val json = """{"v":1,"sentAt":1,"orders":[],"pieces":[],"news":[],"updates":[],"appearance":{"theme":"Forest","textScale":1.0}}"""
        val a = WatchSnapshotCodec.decode(json.toByteArray())!!.appearance!!
        assertEquals("Slide", a.pageTransition)
        assertEquals("Rounded", a.font)
        assertEquals(false, a.borders)
        assertEquals(2, a.highlight)
        assertEquals("Default", a.performance)
        // No dark mode from a phone before 1.6.2: the watch keeps its own Light mode setting.
        assertNull(a.dark)
    }

    @Test
    fun thePhonesDarkModeGoesBothWays() {
        for (dark in listOf(true, false)) {
            val s = snapshot.copy(appearance = WatchAppearance(dark = dark))
            assertEquals(dark, WatchSnapshotCodec.decode(WatchSnapshotCodec.encode(s))!!.appearance!!.dark)
        }
    }
}
