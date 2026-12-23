@file:Suppress("UNUSED_PARAMETER")

package com.parseus.codecinfo.utils

import android.app.Activity
import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import com.parseus.codecinfo.data.ReceivedWearExport

const val ACTION_HANDLE_WEAR_EXPORT = "com.parseus.codecinfo.ACTION_HANDLE_WEAR_EXPORT"
const val EXTRA_WEAR_EXPORT_FILE = "extra_wear_export_file"

suspend fun Context.hasPairedWearDevice(): Boolean = false

fun Context.areWearExportNotificationsEnabled(): Boolean = false

fun showWearExportNotification(context: Context, export: ReceivedWearExport) {}

fun Context.shouldOfferWearNotificationPermission(): Boolean = false

fun cancelWearExportNotification(context: Context) {}

fun openWearNotificationSettings(context: Context) {}

fun requestWearNotificationPermission(
    activity: Activity,
    launcher: ActivityResultLauncher<String>,
) {}

fun handleWearNotificationPermissionResult(activity: Activity, granted: Boolean) {}
