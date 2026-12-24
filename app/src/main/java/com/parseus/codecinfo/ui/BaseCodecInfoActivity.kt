package com.parseus.codecinfo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.metrics.performance.JankStats
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.drm.clearDrmCaches
import com.parseus.codecinfo.utils.createJankStats
import com.parseus.codecinfo.utils.disableApiBlacklistOnPie

abstract class BaseCodecInfoActivity : ComponentActivity() {

    private var jankStats: JankStats? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        disableApiBlacklistOnPie()
        super.onCreate(savedInstanceState)
        instanceCount++
        jankStats = createJankStats(window)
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
