package com.parseus.codecinfo.utils

import android.content.Context
import android.os.Build
import android.view.View
import android.widget.Toast
import com.parseus.codecinfo.R

@Suppress("unused")
fun Context.copyToClipboard(label: String, text: String, view: View? = null) {
    copyPlainTextToClipboard(label, text)

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
    }
}
