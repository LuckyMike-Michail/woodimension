package com.woodimension.app.data.diagnostics

/**
 * Removes anything personal or secret from text before it is stored in the error log or put in
 * a diagnostics report. Applied to every error message and crash report.
 *
 * Redacted: registration codes, design references, email addresses, web links (kept as the site
 * name only), file paths, long numbers (phone numbers, IDs, serials), long tokens (keys,
 * passwords, hashes) and "password=…" style values.
 */
object LogSanitizer {

    private val rules: List<Pair<Regex, String>> = listOf(
        // "Bearer <token>" first, so "Authorization: Bearer <token>" loses the token, not just the word.
        Regex("(?i)\\bbearer\\s+[A-Za-z0-9._~+/-]+=*") to "Bearer [removed]",
        // key=value secrets: password=hunter2, token: abc, api_key=…
        Regex("(?i)\\b(pass(word)?|pwd|secret|token|auth(orization)?|api[_-]?key|key|session|cookie)\\b\\s*[:=]\\s*(?!Bearer \\[removed])\\S+") to "$1=[removed]",
        // Certificate codes (WD-BK-7X92) and design references (WDD-7F3K-92QD).
        Regex("(?i)\\bWDD-[A-Z0-9]{4}-[A-Z0-9]{4}\\b") to "[design reference]",
        Regex("(?i)\\bWD-?[A-Z]{2}-?[A-Z0-9]{4}\\b") to "[registration code]",
        Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}") to "[email]",
        // Links: keep the site, drop the path and query (which can carry tokens or names).
        Regex("(?i)\\b(https?)://([A-Za-z0-9.-]+)[^\\s)\"']*") to "$1://$2/[…]",
        // App storage and shared storage paths can contain user or file names.
        Regex("(/data/(user|data)(_de)?/\\d+/|/storage/|/sdcard/)[^\\s:)\"']*") to "[file path]",
        Regex("content://[^\\s)\"']+") to "[content uri]",
        // Long hex or base64-ish runs: keys, hashes, tokens, device serials.
        Regex("\\b[A-Fa-f0-9]{16,}\\b") to "[id]",
        Regex("\\b[A-Za-z0-9+/_-]{32,}={0,2}") to "[token]",
        // Six or more digits in a row: phone numbers, IMEIs, account numbers.
        Regex("\\+?\\d[\\d -]{5,}\\d") to "[number]",
    )

    fun clean(text: String): String = rules.fold(text) { acc, (regex, replacement) -> acc.replace(regex, replacement) }
}
