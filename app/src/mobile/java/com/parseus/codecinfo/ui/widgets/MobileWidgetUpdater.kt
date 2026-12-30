package com.parseus.codecinfo.ui.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.collection.intSetOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.parseus.codecinfo.data.codecinfo.clearCodecCaches
import com.parseus.codecinfo.data.settingsRepository
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val TAG = "MobileWidgetUpdater"

private val widgetObserverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val widgetObserverStarted = AtomicBoolean(false)

private data class WidgetSettingsSnapshot(
    val filterType: String,
    val showAliases: Boolean,
    val showHwCodecsOnly: Boolean,
    val dynamicTheme: Boolean,
) {
    fun hasFilterChangeFrom(previous: WidgetSettingsSnapshot): Boolean =
        filterType != previous.filterType ||
            showAliases != previous.showAliases ||
            showHwCodecsOnly != previous.showHwCodecsOnly
}

fun startMobileWidgetSettingsObserver(context: Context) {
    if (!widgetObserverStarted.compareAndSet(false, true)) return
    val appContext = context.applicationContext
    widgetObserverScope.launch { updateMobileWidgetOnSettingsChange(appContext) }
}

@Suppress("TooGenericExceptionCaught")
private suspend fun updateMobileWidgetOnSettingsChange(context: Context) {
    val settingsRepository = context.settingsRepository
    settingsRepository.isLoaded.first { it }
    var previousSnapshot: WidgetSettingsSnapshot? = null
    settingsRepository.settingsStateFlow
        .map {
            WidgetSettingsSnapshot(
                filterType = it.filterType,
                showAliases = it.showAliases,
                showHwCodecsOnly = it.showHwCodecsOnly,
                dynamicTheme = it.dynamicTheme,
            )
        }
        .distinctUntilChanged()
        .collect { snapshot ->
            val previous = previousSnapshot
            previousSnapshot = snapshot
            if (previous == null) return@collect

            try {
                val manager = GlanceAppWidgetManager(context)
                if (manager.getGlanceIds(CodecInfoAppWidget::class.java).isNotEmpty()) {
                    if (snapshot.hasFilterChangeFrom(previous)) {
                        clearCodecCaches()
                    }
                    CodecInfoAppWidget().updateAll(context)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to update mobile widget", e)
            }
        }
}

@Suppress("TooGenericExceptionCaught")
suspend fun ensureWidgetPreviewsPublished(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    try {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val component = ComponentName(context, CodecInfoWidgetReceiver::class.java)
        val providerInfo =
            appWidgetManager
                .getInstalledProvidersForPackage(context.packageName, null)
                .firstOrNull { it.provider == component }
        if (providerInfo != null && providerInfo.generatedPreviewCategories == 0) {
            val result =
                GlanceAppWidgetManager(context)
                    .setWidgetPreviews(
                        receiver = CodecInfoWidgetReceiver::class,
                        widgetCategories =
                            intSetOf(
                                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or
                                    AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
                            ),
                    )
            if (result != GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
                Log.w(TAG, "setWidgetPreviews returned result $result")
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to publish widget previews", e)
    }
}

fun isPinWidgetSupported(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(context)?.isRequestPinAppWidgetSupported == true

@Suppress("TooGenericExceptionCaught")
suspend fun requestPinCodecInfoWidget(context: Context): Boolean =
    try {
        GlanceAppWidgetManager(context)
            .requestPinGlanceAppWidget(
                receiver = CodecInfoWidgetReceiver::class.java,
                preview = CodecInfoAppWidget(),
            )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to request pinning widget", e)
        false
    }
