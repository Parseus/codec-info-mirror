package com.parseus.codecinfo.ui

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import com.parseus.codecinfo.utils.WHITESPACE_REGEX

private const val MAX_QUERY_LENGTH = 256
private val SURROUNDING_QUOTES = charArrayOf('"', '\'', '`', '“', '”', '„', '‘', '’', '‚', '«', '»')

/**
 * Forwards text selected in other apps (ACTION_PROCESS_TEXT) to [MainActivity] as a search query.
 * Kept as a separate no-display activity, so that MainActivity is always opened in its own task
 * instead of the caller's one.
 */
class ProcessTextActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Extras come from an arbitrary app, so don't crash on malformed ones.
        val text =
            try {
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
            } catch (_: RuntimeException) {
                null
            }

        sanitizeProcessTextQuery(text)?.let { query ->
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    action = Intent.ACTION_SEARCH
                    putExtra(SearchManager.QUERY, query)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
            )
        }
        finish()
    }
}

internal fun sanitizeProcessTextQuery(text: CharSequence?): String? {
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
