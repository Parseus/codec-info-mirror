package com.parseus.codecinfo.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.metrics.performance.JankStats
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.utils.createJankStats
import com.parseus.codecinfo.utils.disableApiBlacklistOnPie
import com.parseus.codecinfo.utils.dropUnreadableExtras

abstract class BaseCodecInfoActivity : ComponentActivity() {

    private var jankStats: JankStats? = null

    /**
     * By default, intent extras are the initial values of every SavedStateHandle. Launcher
     * activities are exported, so that would let other apps set the internal state of ViewModels.
     */
    override val defaultViewModelCreationExtras: CreationExtras
        get() =
            MutableCreationExtras(super.defaultViewModelCreationExtras).apply {
                set(DEFAULT_ARGS_KEY, Bundle())
            }

    override fun onCreate(savedInstanceState: Bundle?) {
        disableApiBlacklistOnPie()
        intent.dropUnreadableExtras()
        super.onCreate(savedInstanceState)
        instanceCount++
        jankStats = createJankStats(window)
    }

    override fun onNewIntent(intent: Intent) {
        intent.dropUnreadableExtras()
        super.onNewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        jankStats?.isTrackingEnabled = true
    }

    override fun onPause() {
        super.onPause()
        jankStats?.isTrackingEnabled = false
    }

    protected fun clearSavedLists() {
        clearCodecCaches()
        clearDrmCaches()
    }

    override fun onDestroy() {
        instanceCount--
        // The caches are shared with other windows.
        if (isFinishing && instanceCount == 0) {
            clearSavedLists()
        }
        super.onDestroy()
    }

    private companion object {
        var instanceCount = 0
    }
}
