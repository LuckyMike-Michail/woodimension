package com.woodimension.app.data.backup

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * The exported file: a .zip anyone can open, holding woodimension.json (everything), a short
 * README.txt explaining it, and a PNG preview of each design under previews/.
 */
object BackupZip {
    const val DATA_ENTRY = "woodimension.json"
    const val README_ENTRY = "README.txt"
    const val PREVIEWS_DIR = "previews/"
    const val PHOTOS_DIR = "photos/"

    /** A photo's name, as the app makes them (a random id). Anything else in photos/ is ignored. */
    private val photoName = Regex("^[a-f0-9-]{36}\\.jpg$")
    private const val MAX_PHOTO_BYTES = 12L * 1024 * 1024
    private const val MAX_PHOTOS = 200

    /** Larger than any real export; protects against damaged or hostile files. */
    private const val MAX_DATA_BYTES = 32L * 1024 * 1024

    fun readme(appVersion: String, databaseVersion: Int, includesCodes: Boolean): String = """
        Woodimension data export
        ========================

        Made by Woodimension $appVersion (database version $databaseVersion).

        woodimension.json  Everything the app stored on your phone: your designs, your
                           collection and shelf layout, passports, badges, the offline copy
                           of your orders, and your settings. It's plain text; any text
                           editor can open it.
        previews/          A picture of each design, named after its design reference.
        photos/            Your own photos used in designs. They were only ever on your phone.

        Private registration codes: ${if (includesCodes) "INCLUDED. Anyone who has this file can see them. Keep it safe." else "left out. Restored pieces keep their passports, but not their codes."}

        To restore, open Woodimension, go to Profile > Your data > Restore from a file, and
        choose this file.
    """.trimIndent()

    fun write(out: OutputStream, json: String, readme: String, previews: Map<String, ByteArray>, photos: Map<String, ByteArray> = emptyMap()) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(DATA_ENTRY)); zip.write(json.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            zip.putNextEntry(ZipEntry(README_ENTRY)); zip.write(readme.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            previews.forEach { (reference, png) ->
                // References are WDD-XXXX-XXXX, so they're always safe file names.
                zip.putNextEntry(ZipEntry("$PREVIEWS_DIR${reference.filter { it.isLetterOrDigit() || it == '-' }}.png"))
                zip.write(png); zip.closeEntry()
            }
            photos.filterKeys { photoName.matches(it) }.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry("$PHOTOS_DIR$name")); zip.write(bytes); zip.closeEntry()
            }
        }
    }

    /** The JSON inside an export, or the problem with the file. Only woodimension.json is read. */
    fun readData(input: InputStream): Result {
        try {
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry ?: return Result.Failed(BackupProblem.NotWoodimension)
                while (true) {
                    if (entry.name == DATA_ENTRY) {
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(16 * 1024)
                        var total = 0L
                        while (true) {
                            val n = zip.read(chunk)
                            if (n < 0) break
                            total += n
                            if (total > MAX_DATA_BYTES) return Result.Failed(BackupProblem.Broken)
                            buffer.write(chunk, 0, n)
                        }
                        return Result.Ok(buffer.toString(Charsets.UTF_8.name()))
                    }
                    entry = zip.nextEntry ?: return Result.Failed(BackupProblem.NotWoodimension)
                }
            }
        } catch (e: ZipException) {
            return Result.Failed(BackupProblem.Broken)
        } catch (e: java.io.IOException) {
            return Result.Failed(BackupProblem.Broken)
        }
    }

    /**
     * The photos inside an export, by file name: only names the app makes, each at most 12 MB, at most 200. A damaged
     * file gives what could be read. They are checked again before use (BackupManager.restore).
     */
    fun readPhotos(input: InputStream): Map<String, ByteArray> {
        val photos = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.removePrefix(PHOTOS_DIR)
                    if (!entry.name.startsWith(PHOTOS_DIR) || !photoName.matches(name) || photos.size >= MAX_PHOTOS) continue
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(16 * 1024)
                    var total = 0L
                    var tooBig = false
                    while (true) {
                        val n = zip.read(chunk)
                        if (n < 0) break
                        total += n
                        if (total > MAX_PHOTO_BYTES) { tooBig = true; break }
                        buffer.write(chunk, 0, n)
                    }
                    if (!tooBig) photos[name] = buffer.toByteArray()
                }
            }
        } catch (e: java.io.IOException) {
            // Keep what was read.
        }
        return photos
    }

    sealed interface Result {
        data class Ok(val json: String) : Result
        data class Failed(val problem: BackupProblem) : Result
    }
}
