package com.parseus.codecinfo.ui

import android.app.Application
import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.tracing.trace
import com.parseus.codecinfo.data.settingsRepository

class CodecInfoApplication : Application() {

    @OptIn(
        ExperimentalComposeUiApi::class,
        ExperimentalFoundationApi::class,
    )
    override fun onCreate(): Unit =
        trace("CodecInfoApp.onCreate") {
            ComposeFoundationFlags.isLazyLayoutBringIntoViewContentPaddingEnabled = true
            ComposeFoundationFlags.isTextLookaheadOptimizationEnabled = true
            ComposeUiFlags.isInitialFocusOnFocusableAvailable = true
            ComposeUiFlags.isFocusRestorationEnabled = true
            ComposeMaterial3Flags.isPrecisionPointerComponentSizingEnabled = true
            ComposeMaterial3Flags.isSnackbarStylingFixEnabled = true
            super.onCreate()

            // Trigger DataStore initialization early
            settingsRepository
        }
}
