package com.parseus.codecinfo.ui.tiles

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.tracing.trace
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.*
import androidx.wear.protolayout.material3.CardDefaults.filledTonalCardColors
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import com.materialkolor.MaterialKolors
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.ktx.DynamicScheme
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.getCodecDrmCounts
import com.parseus.codecinfo.ui.WearMainActivity
import com.parseus.codecinfo.ui.theme.SeedColor
import com.parseus.codecinfo.ui.theme.TertiarySeedColor
import com.parseus.codecinfo.utils.EXTRA_TAB_POSITION

private val defaultTileColorScheme: ColorScheme by lazy {
    val scheme =
        DynamicScheme(
            seedColor = SeedColor,
            isDark = true,
            style = PaletteStyle.Cmf(tertiarySeedColor = TertiarySeedColor),
            platform = DynamicScheme.Platform.WATCH,
        )
    val colors = MaterialKolors(scheme = scheme, isAmoled = true)
    ColorScheme(
        primary = colors.primary().toArgb().argb,
        primaryDim = (scheme.primaryDim ?: colors.primary().toArgb()).argb,
        primaryContainer = colors.primaryContainer().toArgb().argb,
        onPrimary = colors.onPrimary().toArgb().argb,
        onPrimaryContainer = colors.onPrimaryContainer().toArgb().argb,
        secondary = colors.secondary().toArgb().argb,
        secondaryDim = (scheme.secondaryDim ?: colors.secondary().toArgb()).argb,
        secondaryContainer = colors.secondaryContainer().toArgb().argb,
        onSecondary = colors.onSecondary().toArgb().argb,
        onSecondaryContainer = colors.onSecondaryContainer().toArgb().argb,
        tertiary = colors.tertiary().toArgb().argb,
        tertiaryDim = (scheme.tertiaryDim ?: colors.tertiary().toArgb()).argb,
        tertiaryContainer = colors.tertiaryContainer().toArgb().argb,
        onTertiary = colors.onTertiary().toArgb().argb,
        onTertiaryContainer = colors.onTertiaryContainer().toArgb().argb,
        surfaceContainerLow = colors.surfaceContainerLow().toArgb().argb,
        surfaceContainer = colors.surfaceContainer().toArgb().argb,
        surfaceContainerHigh = colors.surfaceContainerHigh().toArgb().argb,
        onSurface = colors.onSurface().toArgb().argb,
        onSurfaceVariant = colors.onSurfaceVariant().toArgb().argb,
        outline = colors.outline().toArgb().argb,
        outlineVariant = colors.outlineVariant().toArgb().argb,
        background = colors.background().toArgb().argb,
        onBackground = colors.onBackground().toArgb().argb,
        error = colors.error().toArgb().argb,
        errorDim = (scheme.errorDim ?: colors.error().toArgb()).argb,
        errorContainer = colors.errorContainer().toArgb().argb,
        onError = colors.onError().toArgb().argb,
        onErrorContainer = colors.onErrorContainer().toArgb().argb,
    )
}

class CodecInfoTileService : Material3TileService(defaultColorScheme = defaultTileColorScheme) {

    override suspend fun MaterialScope.tileResponse(
        requestParams: RequestBuilders.TileRequest
    ): TileBuilders.Tile =
        trace("tileResponse") {
            val counts = getCodecDrmCounts(context)

            TileBuilders.Tile.Builder()
                .setResourcesVersion(RESOURCES_VERSION)
                .setTileTimeline(
                    TimelineBuilders.Timeline.Builder()
                        .addTimelineEntry(
                            TimelineBuilders.TimelineEntry.Builder()
                                .setLayout(
                                    LayoutElementBuilders.Layout.Builder()
                                        .setRoot(layout(context, counts.codecs, counts.drms))
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build()
        }

    private fun MaterialScope.layout(
        context: Context,
        codecCount: Int,
        drmCount: Int,
    ): LayoutElementBuilders.LayoutElement {
        return primaryLayout(
            mainSlot = {
                buttonGroup {
                    buttonGroupItem {
                        textDataCard(
                            onClick = launchAppAction(InfoType.Audio.tabPosition),
                            width = expand(),
                            height = expand(),
                            colors = filledTonalCardColors(),
                            title = {
                                text(codecCount.toString().layoutString)
                            },
                            content = {
                                text(context.getString(R.string.tile_codecs_label).layoutString)
                            },
                        )
                    }
                    buttonGroupItem {
                        textDataCard(
                            onClick = launchAppAction(InfoType.DRM.tabPosition),
                            width = expand(),
                            height = expand(),
                            colors = filledTonalCardColors(),
                            title = {
                                text(drmCount.toString().layoutString)
                            },
                            content = {
                                text(context.getString(R.string.tile_drms_label).layoutString)
                            },
                        )
                    }
                }
            },
            titleSlot = {
                text(context.getString(R.string.app_name).layoutString)
            },
            bottomSlot = {
                textEdgeButton(
                    onClick = launchAppAction(),
                    labelContent = {
                        text(context.getString(R.string.tile_launch_app).layoutString)
                    },
                )
            },
        )
    }

    private fun launchAppAction(tabPosition: Int? = null): ModifiersBuilders.Clickable {
        val activityBuilder =
            ActionBuilders.AndroidActivity.Builder()
                .setPackageName(packageName)
                .setClassName(WearMainActivity::class.java.name)
        if (tabPosition != null) {
            activityBuilder.addKeyToExtraMapping(
                EXTRA_TAB_POSITION,
                ActionBuilders.intExtra(tabPosition),
            )
        }
        return ModifiersBuilders.Clickable.Builder()
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(activityBuilder.build())
                    .build()
            )
            .setId(if (tabPosition != null) "launch_tab_$tabPosition" else "launch_app")
            .build()
    }

    companion object {
        private const val RESOURCES_VERSION = "1"
    }
}
