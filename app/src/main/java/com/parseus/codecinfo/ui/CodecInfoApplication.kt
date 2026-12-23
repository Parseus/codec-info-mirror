package com.parseus.codecinfo.ui

import android.app.Application
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.tracing.trace
import com.parseus.codecinfo.data.settingsRepository

class CodecInfoApplication : Application() {

    override fun onCreate(): Unit =
        trace("CodecInfoApp.onCreate") {
            ComposeMaterial3Flags.isPrecisionPointerComponentSizingEnabled = true
            ComposeMaterial3Flags.isSnackbarStylingFixEnabled = true
            super.onCreate()

            // Trigger DataStore initialization early
            settingsRepository
        }
}
