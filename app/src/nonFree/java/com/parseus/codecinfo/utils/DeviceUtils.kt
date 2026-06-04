package com.parseus.codecinfo.utils

import android.content.Context
import android.os.Build
import androidx.core.performance.DefaultDevicePerformance
import androidx.core.performance.DevicePerformance
import androidx.core.performance.play.services.PlayServicesDevicePerformance
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight

fun getDevicePerformance(context: Context): DevicePerformance {
    val installSource = context.getInstallSourceFromPackageManager()
    return if (Build.VERSION.SDK_INT >= 24 && installSource == InstallSource.PlayStore
        && isGooglePlayServicesAvailable(context)) {
        PlayServicesDevicePerformance(context.applicationContext)
    } else {
        DefaultDevicePerformance()
    }
}

private fun isGooglePlayServicesAvailable(context: Context): Boolean {
    val availability = GoogleApiAvailabilityLight.getInstance()
    val resultCode = availability.isGooglePlayServicesAvailable(context)
    return resultCode == ConnectionResult.SUCCESS
}
