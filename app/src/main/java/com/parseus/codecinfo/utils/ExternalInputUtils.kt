package com.parseus.codecinfo.utils

import android.content.Intent
import android.os.Bundle

private const val MAX_QUERY_LENGTH = 256
private val SURROUNDING_QUOTES = charArrayOf('"', '\'', '`', '“', '”', '„', '‘', '’', '‚', '«', '»')

/** Cleans up a search query coming from outside of the app. Returns null if nothing is left. */
fun sanitizeSearchQuery(text: CharSequence?): String? {
    if (text.isNullOrBlank()) return null
    // Limit the input before running a regex on a potentially huge selection.
    return text
        .subSequence(0, minOf(text.length, MAX_QUERY_LENGTH * 4))
        .toString()
        .replace(WHITESPACE_REGEX, " ")
        .trim { it.isWhitespace() || it in SURROUNDING_QUOTES }
        .take(MAX_QUERY_LENGTH)
        .trimEnd()
        .ifEmpty { null }
}

/** Removes extras sent by another app if reading any of them would crash. */
fun Intent.dropUnreadableExtras() {
    try {
        // Any lookup unparcels the whole bundle.
        hasExtra("")
    } catch (_: RuntimeException) {
        replaceExtras(null as Bundle?)
    }
}
