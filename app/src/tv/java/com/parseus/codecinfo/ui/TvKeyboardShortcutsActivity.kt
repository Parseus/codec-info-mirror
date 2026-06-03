package com.parseus.codecinfo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.parseus.codecinfo.ui.theme.CodecInfoTheme

class TvKeyboardShortcutsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CodecInfoTheme {
                TvKeyboardShortcutsScreen(onDismiss = { finish() })
            }
        }
    }
}