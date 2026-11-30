package com.woodimension.app.data.update

/** A piece of a release's notes, ready to show in the app. */
sealed interface NoteBlock {
    data class Heading(val text: String) : NoteBlock
    data class Paragraph(val text: String) : NoteBlock
    data class Bullet(val text: String) : NoteBlock
}

/**
 * Turns a GitHub release's Markdown notes into plain blocks the app can show. Only what changed
 * is kept: the notes stop at the "Which APK should I install?" or "Known issues" heading, and the
 * title line, tables and rules are dropped. Links, bold and code marks are removed.
 */
object ReleaseNotesText {
    private val stopHeadings = listOf("which apk", "known issues")

    fun blocks(markdown: String): List<NoteBlock> {
        val out = mutableListOf<NoteBlock>()
        var first = true
        for (raw in markdown.lines()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#")) {
                val text = clean(line.trimStart('#'))
                if (stopHeadings.any { text.lowercase().contains(it) }) break
                // The top "# Woodimension 0.3.0" line repeats the release title.
                if (line.startsWith("# ") && first) { first = false; continue }
                first = false
                if (text.isNotBlank()) out += NoteBlock.Heading(text)
                continue
            }
            first = false
            when {
                line.startsWith("|") || line.matches(Regex("^[-*_]{3,}$")) -> Unit
                line.startsWith("- ") || line.startsWith("* ") -> clean(line.drop(2)).takeIf { it.isNotBlank() }?.let { out += NoteBlock.Bullet(it) }
                line.startsWith(">") -> clean(line.trimStart('>')).takeIf { it.isNotBlank() }?.let { out += NoteBlock.Paragraph(it) }
                // "The full list is in CHANGELOG.md..." points at the website, which the app is replacing.
                line.contains("CHANGELOG.md") -> Unit
                else -> clean(line).takeIf { it.isNotBlank() }?.let { out += NoteBlock.Paragraph(it) }
            }
        }
        return out
    }

    /** Removes Markdown marks: [text](link) becomes text, and bold, italics and code marks go. */
    internal fun clean(text: String): String = text
        .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace(Regex("[*`]{1,3}"), "")
        .trim()
}
