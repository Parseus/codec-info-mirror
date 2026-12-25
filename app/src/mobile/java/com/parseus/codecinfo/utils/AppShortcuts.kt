package com.parseus.codecinfo.utils

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Must match the values in res/xml/shortcuts.xml (both mobile and mobileDebug).
const val ACTION_OPEN_SEARCH = "com.parseus.codecinfo.ACTION_OPEN_SEARCH"
const val ACTION_OPEN_DEVICE_INFO = "com.parseus.codecinfo.ACTION_OPEN_DEVICE_INFO"
const val ACTION_OPEN_DEVICE_ISSUES = "com.parseus.codecinfo.ACTION_OPEN_DEVICE_ISSUES"
const val ACTION_OPEN_TAB = "com.parseus.codecinfo.ACTION_OPEN_TAB"
const val EXTRA_TAB_POSITION = "extra_tab_position"

const val ACTION_OPEN_CODEC = "com.parseus.codecinfo.ACTION_OPEN_CODEC"
private const val EXTRA_CODEC_ID = "extra_codec_id"
private const val EXTRA_CODEC_NAME = "extra_codec_name"
private const val EXTRA_CODEC_IS_AUDIO = "extra_codec_is_audio"

// Launchers usually show up to 4 shortcuts, with at most 2 dynamic ones if there are more.
private const val MAX_RECENT_CODECS = 2

private const val MIN_LARGE_SCREEN_WIDTH_DP = 600

private val recentCodecsMutex = Mutex()

data class RecentCodec(val codecId: String, val codecName: String, val isAudio: Boolean) {

    val shortcutId: String
        get() = "codec:$codecId/$codecName"

    fun toIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(ACTION_OPEN_CODEC)
            .putExtra(EXTRA_CODEC_ID, codecId)
            .putExtra(EXTRA_CODEC_NAME, codecName)
            .putExtra(EXTRA_CODEC_IS_AUDIO, isAudio)

    fun toShortcut(context: Context, rank: Int): ShortcutInfoCompat {
        val intent =
            toIntent(context)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val iconResId = if (isAudio) R.drawable.ic_shortcut_audio else R.drawable.ic_shortcut_video
        return ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(codecName)
            .setLongLabel("$codecName ($codecId)")
            .setIcon(IconCompat.createWithResource(context, iconResId))
            .setIntent(intent)
            .setRank(rank)
            .build()
    }

    companion object {
        fun fromIntent(intent: Intent): RecentCodec? {
            return RecentCodec(
                codecId = intent.getStringExtra(EXTRA_CODEC_ID) ?: return null,
                codecName = intent.getStringExtra(EXTRA_CODEC_NAME) ?: return null,
                isAudio = intent.getBooleanExtra(EXTRA_CODEC_IS_AUDIO, false),
            )
        }
    }
}

/** Small screens would only get a separate full screen task instead of another visible window. */
fun Activity.canShowMultipleWindows(): Boolean =
    isInMultiWindowMode ||
        resources.configuration.smallestScreenWidthDp >= MIN_LARGE_SCREEN_WIDTH_DP

private fun Context.createNewWindowIntent(codec: CodecSimpleInfo?): Intent {
    val intent =
        if (codec != null) {
            RecentCodec(codec.codecId, codec.codecName, codec.isAudio).toIntent(this)
        } else {
            Intent(this, MainActivity::class.java)
        }
    return intent.addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
    )
}

/** Opens a new window, showing details of [codec] if it's provided. */
fun Activity.openNewWindow(codec: CodecSimpleInfo?) {
    startActivity(createNewWindowIntent(codec))
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
fun Context.createNewWindowPendingIntent(codec: CodecSimpleInfo): PendingIntent {
    val intent =
        createNewWindowIntent(codec).apply {
            // Keeps pending intents for different codecs distinct in PendingIntent matching.
            identifier = RecentCodec(codec.codecId, codec.codecName, codec.isAudio).shortcutId
        }
    return PendingIntent.getActivity(
        this,
        0,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

suspend fun addRecentCodecShortcut(context: Context, codec: CodecSimpleInfo) {
    if (Build.VERSION.SDK_INT < 25) return

    val current = RecentCodec(codec.codecId, codec.codecName, codec.isAudio)
    withContext(Dispatchers.IO) {
        recentCodecsMutex.withLock {
            try {
                val previous =
                    ShortcutManagerCompat.getDynamicShortcuts(context)
                        .sortedBy { it.rank }
                        .mapNotNull { RecentCodec.fromIntent(it.intent) }
                if (previous.firstOrNull() == current) return@withLock

                // The system returns shortcuts without their icons, so all of them are rebuilt.
                val shortcuts =
                    (listOf(current) + (previous - current)).take(MAX_RECENT_CODECS).mapIndexed {
                        rank,
                        recent ->
                        recent.toShortcut(context, rank)
                    }
                ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
                ShortcutManagerCompat.reportShortcutUsed(context, current.shortcutId)
            } catch (_: IllegalStateException) {
                // Shortcuts are unavailable while the user is locked.
            }
        }
    }
}
