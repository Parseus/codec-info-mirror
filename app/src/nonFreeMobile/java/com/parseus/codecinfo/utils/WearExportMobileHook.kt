package com.parseus.codecinfo.utils

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.ReceivedWearExport
import com.parseus.codecinfo.ui.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val ACTION_HANDLE_WEAR_EXPORT = "com.parseus.codecinfo.ACTION_HANDLE_WEAR_EXPORT"
const val EXTRA_WEAR_EXPORT_FILE = "extra_wear_export_file"

private const val WEAR_EXPORT_CHANNEL_ID = "wear_exports"
private const val WEAR_EXPORT_NOTIFICATION_ID = 41001

@Volatile private var hadNotificationRationaleBeforeRequest = false

suspend fun Context.hasPairedWearDevice(): Boolean =
    withContext(Dispatchers.IO) {
        val availability = GoogleApiAvailabilityLight.getInstance()
        if (
            availability.isGooglePlayServicesAvailable(this@hasPairedWearDevice) !=
                ConnectionResult.SUCCESS
        ) {
            return@withContext false
        }
        try {
            val capabilityNodes =
                Wearable.getCapabilityClient(this@hasPairedWearDevice)
                    .getCapability(CAPABILITY_WEAR_APP, CapabilityClient.FILTER_ALL)
                    .await()
                    .nodes
            if (capabilityNodes.isNotEmpty()) return@withContext true

            Wearable.getNodeClient(this@hasPairedWearDevice).connectedNodes.await().isNotEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

fun Context.areWearExportNotificationsEnabled(): Boolean =
    NotificationManagerCompat.from(this).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)

fun showWearExportNotification(context: Context, export: ReceivedWearExport) {
    if (!context.areWearExportNotificationsEnabled()) return
    val notificationManager = NotificationManagerCompat.from(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel =
            NotificationChannel(
                    WEAR_EXPORT_CHANNEL_ID,
                    context.getString(R.string.wear_export_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                .apply {
                    description = context.getString(R.string.wear_export_notification_channel_desc)
                }
        context
            .getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(channel)
    }

    val intent =
        Intent(context, MainActivity::class.java).apply {
            action = ACTION_HANDLE_WEAR_EXPORT
            putExtra(EXTRA_WEAR_EXPORT_FILE, export.fileName)
            addFlags(
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NEW_TASK
            )
        }
    val pendingIntent =
        PendingIntent.getActivity(
            context,
            WEAR_EXPORT_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    val notification =
        NotificationCompat.Builder(context, WEAR_EXPORT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_share)
            .setContentTitle(context.getString(R.string.wear_export_received_title))
            .setContentText(
                context.getString(R.string.wear_export_received_message, export.fileName)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

    try {
        notificationManager.notify(WEAR_EXPORT_NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {}
}

fun Context.shouldOfferWearNotificationPermission(): Boolean = !areWearExportNotificationsEnabled()

fun cancelWearExportNotification(context: Context) {
    NotificationManagerCompat.from(context).cancel(WEAR_EXPORT_NOTIFICATION_ID)
}

fun openWearNotificationSettings(context: Context) {
    openAppNotificationSettings(context)
}

fun requestWearNotificationPermission(
    activity: Activity,
    launcher: ActivityResultLauncher<String>,
) {
    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
    ) {
        hadNotificationRationaleBeforeRequest =
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        openAppNotificationSettings(activity)
    }
}

fun handleWearNotificationPermissionResult(activity: Activity, granted: Boolean) {
    val hadRationaleBefore = hadNotificationRationaleBeforeRequest
    hadNotificationRationaleBeforeRequest = false

    if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val hasRationaleAfter =
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        if (!hadRationaleBefore && !hasRationaleAfter) {
            openAppNotificationSettings(activity)
        }
    }
}

private fun openAppNotificationSettings(context: Context) {
    val intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent("android.settings.APP_NOTIFICATION_SETTINGS").apply {
                putExtra("app_package", context.packageName)
                putExtra("app_uid", context.applicationInfo.uid)
            }
        }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${context.packageName}".toUri(),
                )
            )
        } catch (_: ActivityNotFoundException) {}
    }
}
