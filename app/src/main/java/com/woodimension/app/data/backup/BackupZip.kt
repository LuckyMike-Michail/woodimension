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

        Private registration codes: ${if (includesCodes) "INCLUDED. Anyone who has this file can see them. Keep it safe." else "left out. Restored pieces keep their passports, but not their codes."}

        To restore, open Woodimension, go to Profile > Your data > Restore from a file, and
        choose this file.
    """.trimIndent()

    fun write(out: OutputStream, json: String, readme: String, previews: Map<String, ByteArray>) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(DATA_ENTRY)); zip.write(json.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            zip.putNextEntry(ZipEntry(README_ENTRY)); zip.write(readme.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            previews.forEach { (reference, png) ->
                // References are WDD-XXXX-XXXX, so they're always safe file names.
                zip.putNextEntry(ZipEntry("$PREVIEWS_DIR${reference.filter { it.isLetterOrDigit() || it == '-' }}.png"))
                zip.write(png); zip.closeEntry()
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

    sealed interface Result {
        data class Ok(val json: String) : Result
        data class Failed(val problem: BackupProblem) : Result
    }
}
