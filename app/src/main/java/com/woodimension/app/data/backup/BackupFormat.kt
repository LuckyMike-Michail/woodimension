package com.woodimension.app.data.backup

import com.woodimension.app.data.local.AchievementProgressEntity
import com.woodimension.app.data.local.DesignEntity
import com.woodimension.app.data.local.OrderEntity
import com.woodimension.app.data.local.ProductionEventEntity
import com.woodimension.app.data.local.RegisteredProductEntity
import com.woodimension.app.data.model.DesignReference
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Everything the app stores, as one readable JSON document (inside the .zip from [BackupZip]).
 *
 * The rows are written as the database holds them, column by column, with the database version
 * they came from. Reading an older file runs [upgrade]: the same steps as the database migrations
 * in WoodimensionMigrations, applied to the file's rows, so an old backup restores like an old
 * install that was updated.
 */
data class BackupContents(
    val appVersion: String,
    val databaseVersion: Int,
    val exportedAt: Long,
    /** False: registration codes were left out, and [products] have empty codes. */
    val includesCodes: Boolean,
    val designs: List<DesignEntity>,
    val products: List<RegisteredProductEntity>,
    val achievements: List<AchievementProgressEntity>,
    val orders: List<OrderEntity>,
    val events: List<ProductionEventEntity>,
    /** Settings by DataStore key. Values are String, Boolean, Int, Long or Set<String>. */
    val settings: Map<String, Any>,
    /** The customer's photos (photos/ in the file), by file name. Checked again on this phone before they're restored. */
    val photos: Map<String, ByteArray> = emptyMap(),
)

/** What a file holds, shown before anything is restored. */
data class BackupSummary(
    val appVersion: String,
    val databaseVersion: Int,
    val exportedAt: Long,
    val includesCodes: Boolean,
    val designs: Int,
    val pieces: Int,
    val passports: Int,
    val shelved: Int,
    val badges: Int,
    val orders: Int,
    val settings: Int,
)

/** Why a file can't be restored, in words the person can act on. */
enum class BackupProblem(val message: String) {
    NotWoodimension("This isn't a Woodimension data file. Choose a file made with Export my data."),
    Broken("This file is damaged or incomplete, so nothing was restored. Try exporting it again."),
    Newer("This file was made by a newer version of Woodimension. Update the app, then try again."),
}

sealed interface BackupRead {
    data class Ok(val contents: BackupContents) : BackupRead
    data class Failed(val problem: BackupProblem) : BackupRead
}

object BackupFormat {
    const val FORMAT = "woodimension-data"
    const val FORMAT_VERSION = 1

    /** Placeholder for a code that wasn't in the file; never shown as a real code. */
    const val MISSING_CODE_PREFIX = "NOT-IN-BACKUP-"

    fun isMissingCode(code: String) = code.startsWith(MISSING_CODE_PREFIX)

    fun summary(c: BackupContents) = BackupSummary(
        appVersion = c.appVersion,
        databaseVersion = c.databaseVersion,
        exportedAt = c.exportedAt,
        includesCodes = c.includesCodes,
        designs = c.designs.size,
        pieces = c.products.size,
        // Every registered piece has a Woodimension Passport.
        passports = c.products.size,
        shelved = c.products.count { it.shelfId != null },
        badges = c.achievements.count { it.unlockedAt != null },
        orders = c.orders.size,
        settings = c.settings.size,
    )

    // ---- Writing -----------------------------------------------------------------------------

    fun encode(c: BackupContents): String = JSONObject().apply {
        put("format", FORMAT)
        put("formatVersion", FORMAT_VERSION)
        put("appVersion", c.appVersion)
        put("databaseVersion", c.databaseVersion)
        put("exportedAt", c.exportedAt)
        put("includesRegistrationCodes", c.includesCodes)
        put("designs", JSONArray(c.designs.map(::designJson)))
        put("pieces", JSONArray(c.products.map { productJson(it, c.includesCodes) }))
        put("badges", JSONArray(c.achievements.map { JSONObject().put("id", it.id).put("progress", it.progress).put("unlockedAt", it.unlockedAt ?: JSONObject.NULL) }))
        put("orders", JSONArray(c.orders.map(::orderJson)))
        put("productionEvents", JSONArray(c.events.map(::eventJson)))
        put("settings", JSONObject().apply { c.settings.forEach { (k, v) -> put(k, settingJson(v)) } })
    }.toString(2)

    private fun designJson(d: DesignEntity) = JSONObject().apply {
        put("id", d.id); put("name", d.name); put("category", d.categoryId); put("wood", d.woodTypeId); put("shape", d.shapeId)
        put("text", d.text); put("font", d.fontId); put("pattern", d.patternId); put("depth", d.depthId); put("textSize", d.textSizeId)
        put("textOffsetX", d.textOffsetX.toDouble()); put("textOffsetY", d.textOffsetY.toDouble()); put("complete", d.isComplete)
        put("createdAt", d.createdAt); put("updatedAt", d.updatedAt); put("reference", d.reference); put("pieceSize", d.pieceSizeId)
        put("backCustom", d.backCustom); put("backLogoSide", d.backLogoSide); put("backContent", d.backContent); put("backText", d.backText)
        put("backFont", d.backFontId); put("backTextSize", d.backTextSizeId); put("backPicture", d.backPicture)
        put("photo", d.photo); put("photoSize", d.photoSizeId); put("backPhoto", d.backPhoto)
        put("photoCrop", d.photoCrop); put("backPhotoCrop", d.backPhotoCrop)
    }

    private fun productJson(p: RegisteredProductEntity, includeCode: Boolean) = JSONObject().apply {
        put("id", p.id)
        // Private: only written when the person chose to include codes.
        put("registrationCode", if (includeCode && !isMissingCode(p.registrationCode)) p.registrationCode else "")
        put("productName", p.productName); put("category", p.categoryId); put("model", p.modelNumber); put("wood", p.woodTypeId)
        put("manufacturedEpochDay", p.manufacturedEpochDay ?: JSONObject.NULL); put("registeredAt", p.registeredAt)
        put("personalisation", p.personalisation); put("shelf", p.shelfId ?: JSONObject.NULL); put("favourite", p.isFavourite)
        put("verification", p.verificationSource); put("serialNumber", p.serialNumber)
        put("careReminderSince", p.careReminderSince ?: JSONObject.NULL); put("careLastDone", p.careLastDone ?: JSONObject.NULL)
        put("careLastNotified", p.careLastNotified ?: JSONObject.NULL); put("careDoneCount", p.careDoneCount)
    }

    private fun orderJson(o: OrderEntity) = JSONObject().apply {
        put("id", o.id); put("reference", o.reference); put("designId", o.designId ?: JSONObject.NULL); put("design", o.designJson)
        put("productName", o.productName); put("stage", o.stage); put("issue", o.issue ?: JSONObject.NULL); put("submittedAt", o.submittedAt)
        put("estimatedCollectionEpochDay", o.estimatedCollectionEpochDay ?: JSONObject.NULL)
        put("confirmedPriceCents", o.confirmedPriceCents ?: JSONObject.NULL); put("currency", o.currency)
        put("instructions", o.customerInstructions); put("message", o.message); put("updatedAt", o.updatedAt)
        put("lastSyncedAt", o.lastSyncedAt ?: JSONObject.NULL); put("sample", o.isSample); put("lastSeenStage", o.lastSeenStage ?: JSONObject.NULL)
        put("sentVia", o.sentVia); put("items", o.itemsJson)
    }

    private fun eventJson(e: ProductionEventEntity) = JSONObject().apply {
        put("id", e.id); put("orderId", e.orderId); put("stage", e.stage ?: JSONObject.NULL); put("issue", e.issue ?: JSONObject.NULL)
        put("at", e.at); put("message", e.message)
    }

    private fun settingJson(v: Any): JSONObject = when (v) {
        is Boolean -> JSONObject().put("type", "boolean").put("value", v)
        is Int -> JSONObject().put("type", "int").put("value", v)
        is Long -> JSONObject().put("type", "long").put("value", v)
        is Set<*> -> JSONObject().put("type", "stringSet").put("value", JSONArray(v.map { it.toString() }.sorted()))
        else -> JSONObject().put("type", "string").put("value", v.toString())
    }

    // ---- Reading -----------------------------------------------------------------------------

    /** Reads a file's JSON. Anything unexpected is reported as a [BackupProblem], never thrown. */
    fun decode(text: String, currentDatabaseVersion: Int): BackupRead {
        val root = try { JSONObject(text) } catch (e: JSONException) { return BackupRead.Failed(BackupProblem.NotWoodimension) }
        if (root.optString("format") != FORMAT) return BackupRead.Failed(BackupProblem.NotWoodimension)
        return try {
            val formatVersion = root.getInt("formatVersion")
            val dbVersion = root.getInt("databaseVersion")
            if (formatVersion > FORMAT_VERSION || dbVersion > currentDatabaseVersion) return BackupRead.Failed(BackupProblem.Newer)
            if (dbVersion < 1) return BackupRead.Failed(BackupProblem.Broken)
            val contents = BackupContents(
                appVersion = root.getString("appVersion"),
                databaseVersion = dbVersion,
                exportedAt = root.getLong("exportedAt"),
                includesCodes = root.getBoolean("includesRegistrationCodes"),
                designs = root.getJSONArray("designs").objects().map(::readDesign),
                products = root.getJSONArray("pieces").objects().map(::readProduct),
                achievements = root.getJSONArray("badges").objects().map {
                    AchievementProgressEntity(it.getString("id"), it.getInt("progress"), it.optLongOrNull("unlockedAt"))
                },
                orders = root.optJSONArray("orders")?.objects()?.map(::readOrder).orEmpty(),
                events = root.optJSONArray("productionEvents")?.objects()?.map(::readEvent).orEmpty(),
                settings = root.getJSONObject("settings").let { s -> s.keys().asSequence().associateWith { readSetting(s.getJSONObject(it)) } },
            )
            BackupRead.Ok(upgrade(contents, currentDatabaseVersion))
        } catch (e: JSONException) {
            BackupRead.Failed(BackupProblem.Broken)
        } catch (e: IllegalArgumentException) {
            BackupRead.Failed(BackupProblem.Broken)
        }
    }

    /**
     * Brings rows from an older database version up to [target], step by step like the
     * migrations: version 2 gives designs a reference; versions 3 and 4 only add fields with
     * defaults (empty serial numbers, no orders, reminders off), which reading already fills in.
     */
    fun upgrade(c: BackupContents, target: Int): BackupContents {
        var designs = c.designs
        if (c.databaseVersion < 2) {
            val used = mutableSetOf<String>()
            designs = designs.map { d ->
                if (DesignReference.isValid(d.reference) && used.add(d.reference)) d
                else { var r: String; do r = DesignReference.generate() while (!used.add(r)); d.copy(reference = r) }
            }
        }
        return c.copy(designs = designs, databaseVersion = target)
    }

    private fun readDesign(o: JSONObject) = DesignEntity(
        id = o.getLong("id"), name = o.getString("name"), categoryId = o.getString("category"), woodTypeId = o.getString("wood"),
        shapeId = o.getString("shape"), text = o.getString("text"), fontId = o.getString("font"), patternId = o.getString("pattern"),
        depthId = o.getString("depth"), textSizeId = o.getString("textSize"), textOffsetX = o.getDouble("textOffsetX").toFloat(),
        textOffsetY = o.getDouble("textOffsetY").toFloat(), isComplete = o.getBoolean("complete"), createdAt = o.getLong("createdAt"),
        updatedAt = o.getLong("updatedAt"), reference = o.optString("reference"),
        // Backups from before keychain sizes: Small, like the database upgrade.
        pieceSizeId = o.optString("pieceSize").ifEmpty { "small" },
        backCustom = o.optBoolean("backCustom", false), backLogoSide = o.optString("backLogoSide").ifEmpty { "left" },
        backContent = o.optString("backContent").ifEmpty { "text" }, backText = o.optString("backText"),
        backFontId = o.optString("backFont").ifEmpty { "rounded" }, backTextSizeId = o.optString("backTextSize").ifEmpty { "medium" },
        backPicture = o.optString("backPicture").ifEmpty { "heart" },
        photo = o.optString("photo"), photoSizeId = o.optString("photoSize").ifEmpty { "m" }, backPhoto = o.optString("backPhoto"),
        photoCrop = o.optString("photoCrop"), backPhotoCrop = o.optString("backPhotoCrop"),
    )

    private fun readProduct(o: JSONObject) = RegisteredProductEntity(
        id = o.getLong("id"), registrationCode = o.getString("registrationCode"), productName = o.getString("productName"),
        categoryId = o.getString("category"), modelNumber = o.getString("model"), woodTypeId = o.getString("wood"),
        manufacturedEpochDay = o.optLongOrNull("manufacturedEpochDay"), registeredAt = o.getLong("registeredAt"),
        personalisation = o.getString("personalisation"), shelfId = o.optStringOrNull("shelf"), isFavourite = o.getBoolean("favourite"),
        verificationSource = o.getString("verification"), serialNumber = o.optString("serialNumber"),
        careReminderSince = o.optLongOrNull("careReminderSince"), careLastDone = o.optLongOrNull("careLastDone"),
        careLastNotified = o.optLongOrNull("careLastNotified"), careDoneCount = o.optInt("careDoneCount", 0),
    )

    private fun readOrder(o: JSONObject) = OrderEntity(
        id = o.getLong("id"), reference = o.getString("reference"), designId = o.optLongOrNull("designId"), designJson = o.getString("design"),
        productName = o.getString("productName"), stage = o.getString("stage"), issue = o.optStringOrNull("issue"), submittedAt = o.getLong("submittedAt"),
        estimatedCollectionEpochDay = o.optLongOrNull("estimatedCollectionEpochDay"), confirmedPriceCents = o.optLongOrNull("confirmedPriceCents"),
        currency = o.getString("currency"), customerInstructions = o.getString("instructions"), message = o.getString("message"),
        updatedAt = o.getLong("updatedAt"), lastSyncedAt = o.optLongOrNull("lastSyncedAt"), isSample = o.getBoolean("sample"),
        lastSeenStage = o.optStringOrNull("lastSeenStage"), sentVia = o.optString("sentVia", "service"), itemsJson = o.optString("items"),
    )

    private fun readEvent(o: JSONObject) = ProductionEventEntity(
        id = o.getLong("id"), orderId = o.getLong("orderId"), stage = o.optStringOrNull("stage"), issue = o.optStringOrNull("issue"),
        at = o.getLong("at"), message = o.getString("message"),
    )

    private fun readSetting(o: JSONObject): Any = when (o.getString("type")) {
        "boolean" -> o.getBoolean("value")
        "int" -> o.getInt("value")
        "long" -> o.getLong("value")
        "stringSet" -> o.getJSONArray("value").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        "string" -> o.getString("value")
        else -> throw IllegalArgumentException("Unknown setting type")
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.optLongOrNull(key: String): Long? = if (isNull(key) || !has(key)) null else getLong(key)
    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key) || !has(key)) null else getString(key)
}

/** How a restore combines a file with what's already on the phone. */
enum class RestoreMode { Add, Replace }

/**
 * Works out what to insert for a restore, without touching the database (so it can be tested).
 * Replace keeps every id. Add gives imported rows new ids and skips what's already here: designs
 * and orders with the same reference, pieces with the same code or serial number.
 */
object BackupMerge {
    /** What identifies a piece when its code and serial number can't be compared. */
    fun pieceKey(p: RegisteredProductEntity) = "${p.categoryId}|${p.registeredAt}|${p.productName}|${p.personalisation}"

    data class Plan(
        val designs: List<DesignEntity>,
        val products: List<RegisteredProductEntity>,
        val achievements: List<AchievementProgressEntity>,
        /** Orders with the design they point to (old design id, remapped once designs are in). */
        val orders: List<OrderEntity>,
        val eventsByOldOrder: Map<Long, List<ProductionEventEntity>>,
        val skipped: Int,
    )

    fun plan(
        file: BackupContents,
        mode: RestoreMode,
        existingDesignRefs: Set<String> = emptySet(),
        existingCodes: Set<String> = emptySet(),
        existingSerials: Set<String> = emptySet(),
        existingPieceKeys: Set<String> = emptySet(),
        existingOrderRefs: Set<String> = emptySet(),
        existingAchievements: List<AchievementProgressEntity> = emptyList(),
    ): Plan {
        var missing = 0
        // A piece without its code gets a placeholder, so the database's unique code rule holds.
        val withCodes = file.products.map { p ->
            if (p.registrationCode.isNotBlank()) p else p.copy(registrationCode = "${BackupFormat.MISSING_CODE_PREFIX}${p.id}-${missing++}")
        }
        if (mode == RestoreMode.Replace) {
            return Plan(file.designs, withCodes, file.achievements, file.orders, file.events.groupBy { it.orderId }, skipped = 0)
        }
        val designs = file.designs.filter { it.reference !in existingDesignRefs }
        val products = withCodes.filter { p ->
            val sameCode = !BackupFormat.isMissingCode(p.registrationCode) && p.registrationCode in existingCodes
            val sameSerial = p.serialNumber.isNotBlank() && p.serialNumber in existingSerials
            // Pieces exported without their code have no code to match, so the same product registered
            // at the same moment with the same personalisation counts as the same piece.
            val sameKey = pieceKey(p) in existingPieceKeys
            !sameCode && !sameSerial && !sameKey
        }
        val orders = file.orders.filter { it.reference !in existingOrderRefs }
        val current = existingAchievements.associateBy { it.id }
        val achievements = (file.achievements.map { it.id } + current.keys).distinct().map { id ->
            val a = current[id]; val b = file.achievements.firstOrNull { it.id == id }
            AchievementProgressEntity(
                id = id,
                progress = maxOf(a?.progress ?: 0, b?.progress ?: 0),
                unlockedAt = listOfNotNull(a?.unlockedAt, b?.unlockedAt).minOrNull(),
            )
        }
        val skipped = (file.designs.size - designs.size) + (file.products.size - products.size) + (file.orders.size - orders.size)
        return Plan(
            designs.map { it }, products, achievements, orders,
            file.events.filter { e -> orders.any { it.id == e.orderId } }.groupBy { it.orderId }, skipped,
        )
    }
}
