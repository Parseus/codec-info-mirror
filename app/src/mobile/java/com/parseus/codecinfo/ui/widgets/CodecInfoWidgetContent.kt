package com.parseus.codecinfo.ui.widgets

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.ui.MainActivity
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_INFO
import com.parseus.codecinfo.utils.ACTION_OPEN_DEVICE_ISSUES
import com.parseus.codecinfo.utils.ACTION_OPEN_SEARCH
import com.parseus.codecinfo.utils.ACTION_OPEN_TAB
import com.parseus.codecinfo.utils.EXTRA_TAB_POSITION

private val MIN_TOUCH_TARGET = 48.dp
private val COMPACT_HEIGHT_THRESHOLD = 140.dp
private val COMPACT_WIDTH_THRESHOLD = 220.dp
private val EXPANDED_HEIGHT_THRESHOLD = 230.dp

private val SCAFFOLD_HORIZONTAL_PADDING = 12.dp
private val COMPACT_HORIZONTAL_PADDING = 8.dp
private val COMPACT_VERTICAL_PADDING = 8.dp
private val CONTENT_BOTTOM_PADDING = 12.dp
private val CARD_SPACING = 8.dp
private val COMPACT_ROW_SPACING = 4.dp
private val SECTION_SPACING = 8.dp
private val CARD_CORNER_RADIUS = 16.dp
private val PILL_CORNER_RADIUS = 20.dp
private val CARD_PADDING = 8.dp
private val COMPACT_ROW_PADDING_H = 10.dp
private val COMPACT_ROW_PADDING_V = 6.dp
private val PILL_PADDING_H = 10.dp
private val PILL_PADDING_V = 8.dp
private val ICON_SIZE = 18.dp
private val SMALL_ICON_SIZE = 16.dp
private val ICON_LABEL_SPACING = 6.dp
private val COUNT_TOP_SPACING = 2.dp
private val COMPACT_SQUARE_HEIGHT =
    MIN_TOUCH_TARGET * 4 + COMPACT_ROW_SPACING * 2 + COMPACT_VERTICAL_PADDING

private val COUNT_TEXT_SIZE_LARGE = 22.sp
private val COUNT_TEXT_SIZE_COMPACT = 18.sp
private val COUNT_TEXT_SIZE_ROW = 16.sp
private val TITLE_TEXT_SIZE_COMPACT = 14.sp
private val LABEL_TEXT_SIZE = 12.sp
private val SUBLABEL_TEXT_SIZE = 11.sp

private const val WIDGET_URI_BASE = "codecinfo://widget"

internal fun counterColumns(size: DpSize): Int {
    val width = size.width - COMPACT_HORIZONTAL_PADDING * 2
    return when {
        size.height < MIN_TOUCH_TARGET + COMPACT_VERTICAL_PADDING * 2 -> 1
        width >= MIN_TOUCH_TARGET * 3 + CARD_SPACING * 2 -> 3
        width >= MIN_TOUCH_TARGET * 2 + CARD_SPACING -> 2
        else -> 1
    }
}

@Composable
internal fun CodecInfoWidgetContent(summary: WidgetSummary) {
    val size = LocalSize.current
    when {
        size.width < COMPACT_WIDTH_THRESHOLD && size.height >= COMPACT_SQUARE_HEIGHT ->
            CompactSquareContent(summary)
        size.height < COMPACT_HEIGHT_THRESHOLD || size.width < COMPACT_WIDTH_THRESHOLD ->
            CompactStripContent(summary, counterColumns(size))
        size.height < EXPANDED_HEIGHT_THRESHOLD ->
            StandardOrExpandedContent(summary, showBottomActions = false)
        else -> StandardOrExpandedContent(summary, showBottomActions = true)
    }
}

@Composable
private fun CompactStripContent(summary: WidgetSummary, columns: Int) {
    val context = LocalContext.current
    if (columns == 1) {
        Scaffold(
            backgroundColor = GlanceTheme.colors.surface,
            horizontalPadding = 0.dp,
        ) {
            Box(
                modifier =
                    GlanceModifier.fillMaxSize()
                        .clickable(
                            createLaunchAction(
                                context,
                                ACTION_OPEN_TAB,
                                "tab/${InfoType.Audio.tabPosition}",
                                InfoType.Audio.tabPosition,
                            )
                        )
                        .padding(horizontal = COMPACT_HORIZONTAL_PADDING),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        "${context.getString(R.string.widget_codecs_label)} ${summary.totalCodecs}",
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = LABEL_TEXT_SIZE,
                        ),
                    maxLines = 1,
                )
            }
        }
        return
    }
    Scaffold(horizontalPadding = COMPACT_HORIZONTAL_PADDING) {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(vertical = COMPACT_VERTICAL_PADDING),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            if (columns == 2) {
                val codecsLabel = context.getString(R.string.widget_codecs_label)
                val drmsLabel = context.getString(R.string.widget_drms_label)
                CounterCard(
                    iconResId = R.drawable.ic_hardware,
                    count = summary.totalCodecs,
                    label = codecsLabel,
                    sublabel = null,
                    contentDescription =
                        context.getString(
                            R.string.widget_counter_content_description,
                            codecsLabel,
                            summary.totalCodecs,
                        ),
                    isCompact = true,
                    onClick =
                        createLaunchAction(
                            context,
                            ACTION_OPEN_TAB,
                            "tab/${InfoType.Audio.tabPosition}",
                            InfoType.Audio.tabPosition,
                        ),
                )
                Spacer(GlanceModifier.width(CARD_SPACING))
                CounterCard(
                    iconResId = R.drawable.ic_lock,
                    count = summary.drms,
                    label = drmsLabel,
                    sublabel = null,
                    contentDescription =
                        context.getString(
                            R.string.widget_counter_content_description,
                            drmsLabel,
                            summary.drms,
                        ),
                    isCompact = true,
                    onClick =
                        createLaunchAction(
                            context,
                            ACTION_OPEN_TAB,
                            "tab/${InfoType.DRM.tabPosition}",
                            InfoType.DRM.tabPosition,
                        ),
                )
            } else {
                CounterCardsRow(summary = summary, isCompact = true)
            }
        }
    }
}

@Composable
private fun CompactSquareContent(summary: WidgetSummary) {
    val context = LocalContext.current
    Scaffold(horizontalPadding = COMPACT_HORIZONTAL_PADDING) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(bottom = COMPACT_VERTICAL_PADDING)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(MIN_TOUCH_TARGET),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = context.getString(R.string.app_name),
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontWeight = FontWeight.Medium,
                            fontSize = TITLE_TEXT_SIZE_COMPACT,
                        ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight().padding(start = COMPACT_ROW_SPACING),
                )
                CircleIconButton(
                    imageProvider = ImageProvider(R.drawable.ic_search),
                    contentDescription = context.getString(R.string.action_search),
                    backgroundColor = null,
                    contentColor = GlanceTheme.colors.onSurface,
                    onClick = createLaunchAction(context, ACTION_OPEN_SEARCH, "search"),
                )
            }
            CompactSquareRow(
                iconResId = R.drawable.ic_audio,
                label = context.getString(R.string.category_audio),
                count = summary.audioCodecs,
                onClick =
                    createLaunchAction(
                        context,
                        ACTION_OPEN_TAB,
                        "tab/${InfoType.Audio.tabPosition}",
                        InfoType.Audio.tabPosition,
                    ),
            )
            Spacer(GlanceModifier.height(COMPACT_ROW_SPACING))
            CompactSquareRow(
                iconResId = R.drawable.ic_video,
                label = context.getString(R.string.category_video),
                count = summary.videoCodecs,
                onClick =
                    createLaunchAction(
                        context,
                        ACTION_OPEN_TAB,
                        "tab/${InfoType.Video.tabPosition}",
                        InfoType.Video.tabPosition,
                    ),
            )
            Spacer(GlanceModifier.height(COMPACT_ROW_SPACING))
            CompactSquareRow(
                iconResId = R.drawable.ic_lock,
                label = context.getString(R.string.category_drm),
                count = summary.drms,
                onClick =
                    createLaunchAction(
                        context,
                        ACTION_OPEN_TAB,
                        "tab/${InfoType.DRM.tabPosition}",
                        InfoType.DRM.tabPosition,
                    ),
            )
        }
    }
}

@Composable
private fun StandardOrExpandedContent(summary: WidgetSummary, showBottomActions: Boolean) {
    val context = LocalContext.current
    Scaffold(
        horizontalPadding = SCAFFOLD_HORIZONTAL_PADDING,
        titleBar = { WidgetTitleBar(context, summary.hasDeviceWarnings, !showBottomActions) },
    ) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(bottom = CONTENT_BOTTOM_PADDING)) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                CounterCardsRow(summary = summary, isCompact = false)
            }
            if (showBottomActions) {
                Spacer(GlanceModifier.height(SECTION_SPACING))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    ActionPill(
                        iconResId = R.drawable.ic_search,
                        label = context.getString(R.string.action_search),
                        isWarning = false,
                        onClick = createLaunchAction(context, ACTION_OPEN_SEARCH, "search"),
                    )
                    Spacer(GlanceModifier.width(CARD_SPACING))
                    ActionPill(
                        iconResId = R.drawable.ic_device_info,
                        label = context.getString(R.string.device_info),
                        isWarning = false,
                        onClick =
                            createLaunchAction(context, ACTION_OPEN_DEVICE_INFO, "device_info"),
                    )
                    if (summary.hasDeviceWarnings) {
                        Spacer(GlanceModifier.width(CARD_SPACING))
                        ActionPill(
                            iconResId = R.drawable.ic_warning,
                            label = context.getString(R.string.action_warning),
                            isWarning = true,
                            onClick =
                                createLaunchAction(
                                    context,
                                    ACTION_OPEN_DEVICE_ISSUES,
                                    "device_issues",
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTitleBar(
    context: Context,
    hasDeviceWarnings: Boolean,
    showQuickActions: Boolean,
) {
    TitleBar(
        startIcon = ImageProvider(R.drawable.ic_widget_app_icon),
        title = context.getString(R.string.app_name),
        actions = {
            if (hasDeviceWarnings && showQuickActions) {
                CircleIconButton(
                    imageProvider = ImageProvider(R.drawable.ic_warning),
                    contentDescription = context.getString(R.string.action_warning),
                    backgroundColor = null,
                    contentColor = GlanceTheme.colors.error,
                    onClick =
                        createLaunchAction(context, ACTION_OPEN_DEVICE_ISSUES, "device_issues"),
                )
            }
            if (showQuickActions) {
                CircleIconButton(
                    imageProvider = ImageProvider(R.drawable.ic_search),
                    contentDescription = context.getString(R.string.action_search),
                    backgroundColor = null,
                    contentColor = GlanceTheme.colors.onSurface,
                    onClick = createLaunchAction(context, ACTION_OPEN_SEARCH, "search"),
                )
                CircleIconButton(
                    imageProvider = ImageProvider(R.drawable.ic_device_info),
                    contentDescription = context.getString(R.string.device_info),
                    backgroundColor = null,
                    contentColor = GlanceTheme.colors.onSurface,
                    onClick = createLaunchAction(context, ACTION_OPEN_DEVICE_INFO, "device_info"),
                )
            }
        },
    )
}

@Composable
private fun RowScope.CounterCardsRow(summary: WidgetSummary, isCompact: Boolean) {
    val context = LocalContext.current
    val audioLabel = context.getString(R.string.category_audio)
    val videoLabel = context.getString(R.string.category_video)
    val drmLabel = context.getString(R.string.category_drm)
    val audioSublabel =
        if (!isCompact && summary.showHwSublabel && summary.hwAudioCodecs > 0) {
            context.getString(R.string.widget_hw_count, summary.hwAudioCodecs)
        } else {
            null
        }
    val videoSublabel =
        if (!isCompact && summary.showHwSublabel && summary.hwVideoCodecs > 0) {
            context.getString(R.string.widget_hw_count, summary.hwVideoCodecs)
        } else {
            null
        }
    CounterCard(
        iconResId = R.drawable.ic_audio,
        count = summary.audioCodecs,
        label = audioLabel,
        sublabel = audioSublabel,
        contentDescription =
            if (audioSublabel != null) {
                context.getString(
                    R.string.widget_counter_hw_content_description,
                    audioLabel,
                    summary.audioCodecs,
                    summary.hwAudioCodecs,
                )
            } else {
                context.getString(
                    R.string.widget_counter_content_description,
                    audioLabel,
                    summary.audioCodecs,
                )
            },
        isCompact = isCompact,
        onClick =
            createLaunchAction(
                context,
                ACTION_OPEN_TAB,
                "tab/${InfoType.Audio.tabPosition}",
                InfoType.Audio.tabPosition,
            ),
    )
    Spacer(GlanceModifier.width(CARD_SPACING))
    CounterCard(
        iconResId = R.drawable.ic_video,
        count = summary.videoCodecs,
        label = videoLabel,
        sublabel = videoSublabel,
        contentDescription =
            if (videoSublabel != null) {
                context.getString(
                    R.string.widget_counter_hw_content_description,
                    videoLabel,
                    summary.videoCodecs,
                    summary.hwVideoCodecs,
                )
            } else {
                context.getString(
                    R.string.widget_counter_content_description,
                    videoLabel,
                    summary.videoCodecs,
                )
            },
        isCompact = isCompact,
        onClick =
            createLaunchAction(
                context,
                ACTION_OPEN_TAB,
                "tab/${InfoType.Video.tabPosition}",
                InfoType.Video.tabPosition,
            ),
    )
    Spacer(GlanceModifier.width(CARD_SPACING))
    CounterCard(
        iconResId = R.drawable.ic_lock,
        count = summary.drms,
        label = drmLabel,
        sublabel = null,
        contentDescription =
            context.getString(
                R.string.widget_counter_content_description,
                drmLabel,
                summary.drms,
            ),
        isCompact = isCompact,
        onClick =
            createLaunchAction(
                context,
                ACTION_OPEN_TAB,
                "tab/${InfoType.DRM.tabPosition}",
                InfoType.DRM.tabPosition,
            ),
    )
}

@Composable
private fun RowScope.CounterCard(
    @DrawableRes iconResId: Int,
    count: Int,
    label: String,
    sublabel: String?,
    contentDescription: String,
    isCompact: Boolean,
    onClick: Action,
) {
    Column(
        modifier =
            GlanceModifier.defaultWeight()
                .fillMaxHeight()
                .semantics { this.contentDescription = contentDescription }
                .background(GlanceTheme.colors.surface)
                .cornerRadius(CARD_CORNER_RADIUS)
                .clickable(onClick)
                .padding(if (isCompact) COMPACT_ROW_SPACING else CARD_PADDING),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        if (!isCompact) {
            Image(
                provider = ImageProvider(iconResId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                modifier = GlanceModifier.size(ICON_SIZE),
            )
            Spacer(GlanceModifier.height(COUNT_TOP_SPACING))
        }
        Text(
            text = count.toString(),
            style =
                TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) COUNT_TEXT_SIZE_COMPACT else COUNT_TEXT_SIZE_LARGE,
                ),
            maxLines = 1,
        )
        Text(
            text = label,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = LABEL_TEXT_SIZE,
                ),
            maxLines = 1,
        )
        if (sublabel != null) {
            Text(
                text = sublabel,
                style =
                    TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = SUBLABEL_TEXT_SIZE,
                    ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactSquareRow(
    @DrawableRes iconResId: Int,
    label: String,
    count: Int,
    onClick: Action,
) {
    val context = LocalContext.current
    val rowDescription =
        context.getString(R.string.widget_counter_content_description, label, count)
    Row(
        modifier =
            GlanceModifier.fillMaxWidth()
                .height(MIN_TOUCH_TARGET)
                .semantics { contentDescription = rowDescription }
                .background(GlanceTheme.colors.surface)
                .cornerRadius(CARD_CORNER_RADIUS)
                .clickable(onClick)
                .padding(horizontal = COMPACT_ROW_PADDING_H, vertical = COMPACT_ROW_PADDING_V),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(iconResId),
            contentDescription = null,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
            modifier = GlanceModifier.size(SMALL_ICON_SIZE),
        )
        Spacer(GlanceModifier.width(ICON_LABEL_SPACING))
        Text(
            text = label,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = LABEL_TEXT_SIZE,
                ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            text = count.toString(),
            style =
                TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = COUNT_TEXT_SIZE_ROW,
                ),
            maxLines = 1,
        )
    }
}

@Composable
private fun RowScope.ActionPill(
    @DrawableRes iconResId: Int,
    label: String,
    isWarning: Boolean,
    onClick: Action,
) {
    val backgroundColor =
        if (isWarning) GlanceTheme.colors.errorContainer else GlanceTheme.colors.secondaryContainer
    val contentColor =
        if (isWarning) {
            GlanceTheme.colors.onErrorContainer
        } else {
            GlanceTheme.colors.onSecondaryContainer
        }
    Box(
        modifier =
            GlanceModifier.defaultWeight()
                .height(MIN_TOUCH_TARGET)
                .background(backgroundColor)
                .cornerRadius(PILL_CORNER_RADIUS)
                .clickable(onClick)
                .padding(horizontal = PILL_PADDING_H, vertical = PILL_PADDING_V),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            Image(
                provider = ImageProvider(iconResId),
                contentDescription = null,
                colorFilter = ColorFilter.tint(contentColor),
                modifier = GlanceModifier.size(SMALL_ICON_SIZE),
            )
            Spacer(GlanceModifier.width(ICON_LABEL_SPACING))
            Text(
                text = label,
                style =
                    TextStyle(
                        color = contentColor,
                        fontWeight = FontWeight.Medium,
                        fontSize = LABEL_TEXT_SIZE,
                    ),
                maxLines = 1,
            )
        }
    }
}

private fun createLaunchAction(
    context: Context,
    action: String,
    uriPath: String,
    tabPosition: Int? = null,
): Action {
    val intent =
        Intent(context, MainActivity::class.java).apply {
            this.action = action
            // Distinct data URIs prevent PendingIntent.filterEquals from conflating tab extras.
            data = "$WIDGET_URI_BASE/$uriPath".toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (tabPosition != null) {
                putExtra(EXTRA_TAB_POSITION, tabPosition)
            }
        }
    return actionStartActivity(intent)
}
