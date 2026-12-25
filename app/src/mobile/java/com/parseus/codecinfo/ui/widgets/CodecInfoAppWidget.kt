package com.parseus.codecinfo.ui.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.settingsRepository
import kotlinx.coroutines.CancellationException

private val PREVIEW_SIZE_COMPACT = DpSize(180.dp, 110.dp)
private val PREVIEW_SIZE_STANDARD = DpSize(270.dp, 140.dp)

class CodecInfoAppWidget : GlanceAppWidget(errorUiLayout = R.layout.widget_error) {

    override val sizeMode: SizeMode = SizeMode.Exact

    override val previewSizeMode: PreviewSizeMode =
        SizeMode.Responsive(setOf(PREVIEW_SIZE_COMPACT, PREVIEW_SIZE_STANDARD))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = loadWidgetSummary(context)
        val dynamicTheme = context.settingsRepository.getSettingsSync().dynamicTheme
        val contrastLevel = readSystemContrastLevel(context)
        provideContent {
            CodecInfoWidgetTheme(dynamicColor = dynamicTheme, contrastLevel = contrastLevel) {
                CodecInfoWidgetContent(summary = summary)
            }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val summary =
            try {
                loadWidgetSummary(context)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                previewWidgetSummary()
            }
        val dynamicTheme = context.settingsRepository.getSettingsSync().dynamicTheme
        val contrastLevel = readSystemContrastLevel(context)
        provideContent {
            CodecInfoWidgetTheme(dynamicColor = dynamicTheme, contrastLevel = contrastLevel) {
                CodecInfoWidgetContent(summary = summary)
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        val fallback = RemoteViews(context.packageName, R.layout.widget_error)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }
}
