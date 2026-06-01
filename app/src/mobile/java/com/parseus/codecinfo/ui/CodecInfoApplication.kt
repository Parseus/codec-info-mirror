package com.parseus.codecinfo.ui

import android.app.Application
import androidx.tracing.trace
import com.parseus.codecinfo.data.settingsRepository

class CodecInfoApplication : Application() {

    override fun onCreate(): Unit = trace("CodecInfoApp.onCreate") {
        super.onCreate()

        // Trigger DataStore initialization early
        settingsRepository
    }

}
