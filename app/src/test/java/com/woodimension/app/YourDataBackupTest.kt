package com.woodimension.app

import com.woodimension.app.data.backup.BackupContents
import com.woodimension.app.data.backup.BackupFormat
import com.woodimension.app.data.backup.BackupMerge
import com.woodimension.app.data.backup.BackupProblem
import com.woodimension.app.data.backup.BackupRead
import com.woodimension.app.data.backup.BackupZip
import com.woodimension.app.data.backup.RestoreMode
import com.woodimension.app.data.local.AchievementProgressEntity
import com.woodimension.app.data.local.DesignEntity
import com.woodimension.app.data.local.OrderEntity
import com.woodimension.app.data.local.ProductionEventEntity
import com.woodimension.app.data.local.RegisteredProductEntity
import com.woodimension.app.data.model.DesignReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** Your data: the export file, reading it back, rejecting bad files, and how a restore combines it. */
class YourDataBackupTest {
    private val dbVersion = 4

    private fun design(id: Long, reference: String = DesignReference.generate()) = DesignEntity(
        id = id, name = "Tag $id", categoryId = "keychain", woodTypeId = "birch", shapeId = "tag", text = "HI", fontId = "rounded",
        patternId = "none", depthId = "medium", textSizeId = "m", textOffsetX = 0.25f, textOffsetY = -0.5f, isComplete = true,
        createdAt = 1, updatedAt = 2, reference = reference,
    )

    private fun piece(id: Long, code: String, serial: String = "") = RegisteredProductEntity(
        id = id, registrationCode = code, productName = "Keychain", categoryId = "keychain", modelNumber = "KC-1", woodTypeId = "birch",
        manufacturedEpochDay = 20000, registeredAt = 5, personalisation = "AB", shelfId = "desk", isFavourite = true, verificationSource = "demo",
        serialNumber = serial, careReminderSince = 10, careLastDone = 20, careLastNotified = null, careDoneCount = 2,
    )

    private fun order(id: Long, reference: String, designId: Long?) = OrderEntity(
        id = id, reference = reference, designId = designId, designJson = "{}", productName = "Keychain", stage = "submitted", issue = null,
        submittedAt = 1, estimatedCollectionEpochDay = null, confirmedPriceCents = 500, currency = "EUR", customerInstructions = "note",
        message = "", updatedAt = 2, lastSyncedAt = null, isSample = false, lastSeenStage = null, sentVia = "email",
    )

    private fun contents(includesCodes: Boolean = false, version: Int = dbVersion) = BackupContents(
        appVersion = "0.3.0", databaseVersion = version, exportedAt = 1234, includesCodes = includesCodes,
        designs = listOf(design(1), design(2)),
        products = listOf(piece(1, "WDKC11112222", "WDS-2026-KC-00001"), piece(2, "WDBK33334444")),
        achievements = listOf(AchievementProgressEntity("first_creation", 1, 99L), AchievementProgressEntity("curator", 2, null)),
        orders = listOf(order(1, "WDO-AAAA-BBBB", 1)),
        events = listOf(ProductionEventEntity(1, 1, "submitted", null, 7, "")),
        settings = mapOf("theme_mode" to "Dark", "haptics" to false, "highlight_level" to 3, "last" to 9L, "dismissed_announcements" to setOf("spruce", "winter")),
    )

    @Test
    fun anExportReadsBackExactly() {
        val original = contents(includesCodes = true)
        val read = BackupFormat.decode(BackupFormat.encode(original), dbVersion)
        assertTrue(read is BackupRead.Ok)
        assertEquals(original, (read as BackupRead.Ok).contents)
    }

    @Test
    fun privateCodesAreLeftOutUnlessAskedFor() {
        val without = BackupFormat.encode(contents(includesCodes = false))
        assertFalse("no code in the file", without.contains("WDKC11112222") || without.contains("WDBK33334444"))
        val with = BackupFormat.encode(contents(includesCodes = true))
        assertTrue(with.contains("WDKC11112222"))
        // Even the readme says which it is.
        assertTrue(BackupZip.readme("0.3.0", 4, false).contains("left out"))
        assertTrue(BackupZip.readme("0.3.0", 4, true).contains("INCLUDED"))
    }

    @Test
    fun theSummaryCountsWhatsInTheFile() {
        val s = BackupFormat.summary(contents())
        assertEquals(2, s.designs); assertEquals(2, s.pieces); assertEquals(2, s.passports); assertEquals(2, s.shelved)
        assertEquals(1, s.badges); assertEquals(1, s.orders); assertEquals(5, s.settings)
    }

    @Test
    fun badFilesAreRejectedWithoutCrashing() {
        fun problem(text: String) = (BackupFormat.decode(text, dbVersion) as BackupRead.Failed).problem
        assertEquals(BackupProblem.NotWoodimension, problem("not json at all"))
        assertEquals(BackupProblem.NotWoodimension, problem("""{"hello": "world"}"""))
        assertEquals(BackupProblem.NotWoodimension, problem("[1,2,3]"))
        // Cut off in the middle.
        val json = BackupFormat.encode(contents())
        assertEquals(BackupProblem.NotWoodimension, problem(json.take(json.length / 2)))
        // Right format marker, missing parts.
        assertEquals(BackupProblem.Broken, problem("""{"format":"woodimension-data","formatVersion":1,"databaseVersion":4,"appVersion":"x"}"""))
        // From a newer app or database.
        assertEquals(BackupProblem.Newer, problem(json.replace("\"databaseVersion\": 4", "\"databaseVersion\": 5")))
        assertEquals(BackupProblem.Newer, problem(json.replace("\"formatVersion\": 1", "\"formatVersion\": 2")))
        // Nonsense database version.
        assertEquals(BackupProblem.Broken, problem(json.replace("\"databaseVersion\": 4", "\"databaseVersion\": 0")))
    }

    @Test
    fun olderFilesGoThroughTheSameSteps() {
        // A version-1 file has designs with no references: they're given valid, distinct ones.
        val old = contents(version = 1).copy(designs = listOf(design(1, reference = ""), design(2, reference = "")))
        val read = BackupFormat.decode(BackupFormat.encode(old), dbVersion) as BackupRead.Ok
        assertEquals(dbVersion, read.contents.databaseVersion)
        val refs = read.contents.designs.map { it.reference }
        assertTrue(refs.all { DesignReference.isValid(it) })
        assertEquals(2, refs.toSet().size)
        // Existing valid references are kept.
        val validOld = contents(version = 1)
        val keep = BackupFormat.upgrade(validOld, dbVersion).designs.map { it.reference }
        assertEquals(validOld.designs.map { it.reference }, keep)
    }

    @Test
    fun theZipRoundTripsAndOnlyReadsTheDataFile() {
        val out = ByteArrayOutputStream()
        BackupZip.write(out, "{\"a\":1}", "readme", mapOf("WDD-ABCD-1234" to byteArrayOf(1, 2, 3)))
        val result = BackupZip.readData(ByteArrayInputStream(out.toByteArray()))
        assertEquals("{\"a\":1}", (result as BackupZip.Result.Ok).json)
    }

    @Test
    fun filesThatAreNotAnExportAreRefused() {
        assertTrue(BackupZip.readData(ByteArrayInputStream("plain text".toByteArray())) is BackupZip.Result.Failed)
        assertTrue(BackupZip.readData(ByteArrayInputStream(ByteArray(0))) is BackupZip.Result.Failed)
        val noData = ByteArrayOutputStream().also { java.util.zip.ZipOutputStream(it).use { z -> z.putNextEntry(java.util.zip.ZipEntry("other.txt")); z.write(1); z.closeEntry() } }
        assertEquals(BackupProblem.NotWoodimension, ((BackupZip.readData(ByteArrayInputStream(noData.toByteArray()))) as BackupZip.Result.Failed).problem)
    }

    @Test
    fun replaceKeepsEverythingAsItWas() {
        val plan = BackupMerge.plan(contents(includesCodes = true), RestoreMode.Replace)
        assertEquals(2, plan.designs.size); assertEquals(2, plan.products.size); assertEquals(1, plan.orders.size)
        assertEquals(0, plan.skipped)
        assertEquals(1, plan.eventsByOldOrder[1L]?.size)
    }

    @Test
    fun addSkipsWhatIsAlreadyHere() {
        val file = contents(includesCodes = true)
        val plan = BackupMerge.plan(
            file, RestoreMode.Add,
            existingDesignRefs = setOf(file.designs[0].reference),
            existingCodes = setOf("WDKC11112222"),
            existingOrderRefs = setOf("WDO-AAAA-BBBB"),
            existingAchievements = listOf(AchievementProgressEntity("curator", 3, 50L)),
        )
        assertEquals(listOf(file.designs[1]), plan.designs)
        assertEquals(listOf("WDBK33334444"), plan.products.map { it.registrationCode })
        assertTrue(plan.orders.isEmpty())
        assertEquals(3, plan.skipped)
        // Badges: the highest progress and the earliest unlock win; nothing is taken away.
        val curator = plan.achievements.first { it.id == "curator" }
        assertEquals(3, curator.progress); assertEquals(50L, curator.unlockedAt)
        assertEquals(99L, plan.achievements.first { it.id == "first_creation" }.unlockedAt)
    }

    @Test
    fun piecesWithoutCodesGetDistinctPlaceholders() {
        val file = contents(includesCodes = false).let { it.copy(products = it.products.map { p -> p.copy(registrationCode = "") }) }
        val plan = BackupMerge.plan(file, RestoreMode.Replace)
        val codes = plan.products.map { it.registrationCode }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.all { BackupFormat.isMissingCode(it) })
        // A restored piece with no code never matches a real one by code when adding...
        val add = BackupMerge.plan(file, RestoreMode.Add, existingCodes = setOf("WDKC11112222"))
        assertEquals(2, add.products.size)
        // ...but a piece that's already here (same product, time and personalisation) isn't added twice.
        val again = BackupMerge.plan(file, RestoreMode.Add, existingPieceKeys = file.products.map(BackupMerge::pieceKey).toSet())
        assertEquals(0, again.products.size)
        assertEquals(2, again.skipped)
    }
}
