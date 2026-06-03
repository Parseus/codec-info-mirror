package com.parseus.codecinfo.utils

import android.content.Context
import android.os.Build
import androidx.core.performance.DefaultDevicePerformance
import androidx.core.performance.DevicePerformance
import androidx.core.performance.play.services.PlayServicesDevicePerformance

fun getDevicePerformance(context: Context): DevicePerformance {
    val installSource = context.getInstallSourceFromPackageManager()
    return if (Build.VERSION.SDK_INT >= 24 && installSource == InstallSource.PlayStore
        && isGooglePlayServicesAvailable(context)) {
        PlayServicesDevicePerformance(context.applicationContext)
    } else {
        DefaultDevicePerformance()
    }
}