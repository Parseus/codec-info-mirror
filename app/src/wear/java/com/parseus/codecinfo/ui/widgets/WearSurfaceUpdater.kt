package com.parseus.codecinfo.ui.widgets

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.wear.tiles.TileService
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.tiles.CodecInfoTileService
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val TAG = "WearSurfaceUpdater"

private data class WearSurfaceSettings(
    val filterType: String,
    val showAliases: Boolean,
    val showHwCodecsOnly: Boolean,
    val dynamicTheme: Boolean,
) {
    fun hasSameCodecFilter(other: WearSurfaceSettings): Boolean =
        filterType == other.filterType &&
            showAliases == other.showAliases &&
            showHwCodecsOnly == other.showHwCodecsOnly
}

private val surfaceUpdaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val isObserverStarted = AtomicBoolean(false)

/**
 * Starts a process-scoped observer that updates the tile and widget whenever a relevant setting
 * changes, so closing the activity does not cancel an in-flight surface update.
 */
fun ensureWearSurfaceUpdatesStarted(context: Context) {
    if (!isObserverStarted.compareAndSet(false, true)) return
    val appContext = context.applicationContext
    surfaceUpdaterScope.launch { updateWearSurfacesOnSettingsChange(appContext) }
}

private suspend fun updateWearSurfacesOnSettingsChange(context: Context) {
    val settingsRepository = context.settingsRepository
    settingsRepository.isLoaded.first { it }
    var previousSettings: WearSurfaceSettings? = null
    settingsRepository.settingsStateFlow
        .map {
            WearSurfaceSettings(
                filterType = it.filterType,
                showAliases = it.showAliases,
                showHwCodecsOnly = it.showHwCodecsOnly,
                dynamicTheme = it.dynamicTheme,
            )
        }
        .distinctUntilChanged()
        .collect { current ->
            val previous = previousSettings
            previousSettings = current
            if (previous == null) return@collect

            if (!current.hasSameCodecFilter(previous)) {
                // Cached lists are still filtered with the previous settings.
                clearCodecCaches()
            }
            updateWearSurfaces(context)
        }
}

private suspend fun updateWearSurfaces(context: Context) {
    TileService.getUpdater(context).requestUpdate(CodecInfoTileService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        // Widget updates can fail across Glance/Binder boundaries; CancellationException is
        // rethrown.
        @Suppress("TooGenericExceptionCaught")
        try {
            CodecInfoWidget().triggerUpdateAll(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update the widget", e)
        }
    }
}
