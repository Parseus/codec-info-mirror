package com.parseus.codecinfo.ui.widgets

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.wear.tiles.TileService
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.tiles.CodecInfoTileService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val TAG = "WearSurfaceUpdater"

/** Updates the tile and the widget after every change of a setting that affects their content. */
suspend fun updateWearSurfacesOnSettingsChange(context: Context) {
    val settingsRepository = context.settingsRepository
    settingsRepository.isLoaded.first { it }
    settingsRepository.settingsStateFlow
        .map { listOf(it.filterType, it.showAliases, it.showHwCodecsOnly, it.dynamicTheme) }
        .distinctUntilChanged()
        .drop(1)
        .collect {
            // Cached lists are still filtered with the previous settings.
            clearCodecCaches()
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
