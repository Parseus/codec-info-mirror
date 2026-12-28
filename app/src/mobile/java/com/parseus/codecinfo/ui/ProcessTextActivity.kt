package com.parseus.codecinfo.ui

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.os.Bundle
import com.parseus.codecinfo.utils.sanitizeSearchQuery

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

        sanitizeSearchQuery(text)?.let { query ->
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
