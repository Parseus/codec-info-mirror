package com.parseus.codecinfo.ui.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.remote.creation.compose.action.RemoteAction
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemotePaddingValues
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.fillMaxHeight
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.fillMaxWidth
import androidx.compose.remote.creation.compose.modifier.height
import androidx.compose.remote.creation.compose.modifier.width
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rf
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.runtime.Composable
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.WearWidgetBrush
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.WearWidgetDocument
import androidx.glance.wear.color
import androidx.glance.wear.core.ContainerInfo
import androidx.glance.wear.core.WearWidgetParams
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.remote.material3.RemoteCard
import androidx.wear.compose.remote.material3.RemoteCardDefaults
import androidx.wear.compose.remote.material3.RemoteColorScheme
import androidx.wear.compose.remote.material3.RemoteMaterialTheme
import androidx.wear.compose.remote.material3.RemoteText
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecDrmCounts
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.getCodecDrmCounts
import com.parseus.codecinfo.data.settingsRepository
import com.parseus.codecinfo.ui.WearMainActivity
import com.parseus.codecinfo.ui.theme.getCodecInfoColorScheme
import com.parseus.codecinfo.utils.createOpenTabIntent

@RequiresApi(Build.VERSION_CODES.Q)
class CodecInfoWidget : GlanceWearWidget() {

    override suspend fun provideWidgetData(
        context: Context,
        params: WearWidgetParams,
    ): WearWidgetData {
        // Also waits for the settings to be loaded.
        val counts = getCodecDrmCounts(context)
        val dynamicColor = context.settingsRepository.getSettingsSync().dynamicTheme
        return createCodecInfoWidgetDocument(
            context = context,
            counts = counts,
            colorScheme = getCodecInfoColorScheme(context, dynamicColor),
            isLarge = params.containerType == ContainerInfo.CONTAINER_TYPE_LARGE,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.Q)
internal fun createCodecInfoWidgetDocument(
    context: Context,
    counts: CodecDrmCounts,
    colorScheme: ColorScheme,
    isLarge: Boolean,
): WearWidgetDocument {
    val remoteColorScheme = RemoteColorScheme(colorScheme)
    val appName = context.getString(R.string.app_name)
    val codecsLabel = context.getString(R.string.tile_codecs_label)
    val drmsLabel = context.getString(R.string.tile_drms_label)
    return WearWidgetDocument(
        background = WearWidgetBrush.color(remoteColorScheme.surfaceContainerLow)
    ) {
        RemoteMaterialTheme(colorScheme = remoteColorScheme) {
            val openCodecsTab = rememberPendingIntentAction {
                createLaunchPendingIntent(it, InfoType.Audio.tabPosition)
            }
            val openDrmsTab = rememberPendingIntentAction {
                createLaunchPendingIntent(it, InfoType.DRM.tabPosition)
            }
            if (isLarge) {
                LargeWidgetContent(
                    appName = appName,
                    counts = counts,
                    codecsLabel = codecsLabel,
                    drmsLabel = drmsLabel,
                    onCodecsClick = openCodecsTab,
                    onDrmsClick = openDrmsTab,
                )
            } else {
                SmallWidgetContent(
                    counts = counts,
                    codecsLabel = codecsLabel,
                    drmsLabel = drmsLabel,
                    onCodecsClick = openCodecsTab,
                    onDrmsClick = openDrmsTab,
                )
            }
        }
    }
}

@RemoteComposable
@Composable
private fun SmallWidgetContent(
    counts: CodecDrmCounts,
    codecsLabel: String,
    drmsLabel: String,
    onCodecsClick: RemoteAction,
    onDrmsClick: RemoteAction,
) {
    RemoteRow(
        modifier = RemoteModifier.fillMaxSize(),
        verticalAlignment = RemoteAlignment.CenterVertically,
    ) {
        CountColumn(
            counts.codecs,
            codecsLabel,
            RemoteModifier.weight(1f.rf).fillMaxHeight().clickable(onCodecsClick),
        )
        CountColumn(
            counts.drms,
            drmsLabel,
            RemoteModifier.weight(1f.rf).fillMaxHeight().clickable(onDrmsClick),
        )
    }
}

@RemoteComposable
@Composable
private fun LargeWidgetContent(
    appName: String,
    counts: CodecDrmCounts,
    codecsLabel: String,
    drmsLabel: String,
    onCodecsClick: RemoteAction,
    onDrmsClick: RemoteAction,
) {
    RemoteColumn(
        modifier = RemoteModifier.fillMaxSize(),
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        RemoteText(
            text = appName.rs,
            color = RemoteMaterialTheme.colorScheme.onSurface,
            style = RemoteMaterialTheme.typography.titleMedium,
        )
        // The Wear OS 7 renderer ignores spacedBy() when measuring weights, which clips the cards.
        RemoteBox(modifier = RemoteModifier.height(8.rdp)) {}
        RemoteRow(modifier = RemoteModifier.fillMaxWidth().weight(1f.rf)) {
            CountCard(counts.codecs, codecsLabel, onCodecsClick, RemoteModifier.weight(1f.rf))
            RemoteBox(modifier = RemoteModifier.width(4.rdp)) {}
            CountCard(counts.drms, drmsLabel, onDrmsClick, RemoteModifier.weight(1f.rf))
        }
    }
}

@RemoteComposable
@Composable
private fun CountCard(
    count: Int,
    label: String,
    onClick: RemoteAction,
    modifier: RemoteModifier = RemoteModifier,
) {
    RemoteCard(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        colors =
            RemoteCardDefaults.cardColors(
                containerColor = RemoteMaterialTheme.colorScheme.surfaceContainerHigh
            ),
        contentPadding = RemotePaddingValues(4.rdp),
    ) {
        CountColumn(count, label, RemoteModifier.fillMaxSize())
    }
}

@RemoteComposable
@Composable
private fun CountColumn(
    count: Int,
    label: String,
    modifier: RemoteModifier = RemoteModifier,
) {
    RemoteColumn(
        modifier = modifier,
        verticalArrangement = RemoteArrangement.Center,
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        RemoteText(
            text = count.toString().rs,
            color = RemoteMaterialTheme.colorScheme.primary,
            style = RemoteMaterialTheme.typography.numeralExtraSmall,
        )
        RemoteText(
            text = label.rs,
            color = RemoteMaterialTheme.colorScheme.onSurfaceVariant,
            style = RemoteMaterialTheme.typography.labelMedium,
        )
    }
}

private fun createLaunchPendingIntent(context: Context, tabPosition: Int? = null): PendingIntent {
    val intent =
        if (tabPosition != null) {
            createOpenTabIntent(context, WearMainActivity::class.java, tabPosition)
        } else {
            Intent(context, WearMainActivity::class.java)
        }
    val requestCode = if (tabPosition != null) tabPosition + 1 else 0
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
