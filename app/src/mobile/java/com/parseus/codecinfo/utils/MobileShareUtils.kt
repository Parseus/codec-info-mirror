package com.parseus.codecinfo.utils

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.chooser.ChooserAction
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import com.parseus.codecinfo.data.ExportFormat
import com.parseus.codecinfo.data.ExportScope

const val ACTION_SHARE_LIST = "com.parseus.codecinfo.ACTION_SHARE_LIST"
const val ACTION_SHARE_ALL = "com.parseus.codecinfo.ACTION_SHARE_ALL"
const val ACTION_SHARE_DETAILS = "com.parseus.codecinfo.ACTION_SHARE_DETAILS"
const val EXTRA_EXPORT_FORMAT = "extra_export_format"
const val EXTRA_EXPORT_SCOPE = "extra_export_scope"

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
fun Activity.createShareAction(
    targetActivity: Activity,
    title: String,
    @DrawableRes iconResId: Int,
    action: String,
    option: Int,
    scope: ExportScope,
    format: ExportFormat,
): ChooserAction {
    val intent =
        Intent(this, targetActivity::class.java).apply {
            this.action = action
            // Keeps pending intents from share sheets opened in different windows separate.
            identifier = "$scope/${format.prefValue}"
            putExtra("share_option", option)
            putExtra(EXTRA_EXPORT_FORMAT, format.prefValue)
            putExtra(EXTRA_EXPORT_SCOPE, scope)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

    val pendingIntent =
        PendingIntent.getActivity(
            this,
            option,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    return ChooserAction.Builder(
            Icon.createWithResource(this, iconResId),
            title,
            pendingIntent,
        )
        .build()
}
