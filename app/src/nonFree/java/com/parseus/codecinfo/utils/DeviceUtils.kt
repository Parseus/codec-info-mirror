package com.parseus.codecinfo.utils

import android.content.Context
import androidx.core.performance.DefaultDevicePerformance
import androidx.core.performance.DevicePerformance
import androidx.core.performance.play.services.PlayServicesDevicePerformance
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight

private val devicePerformanceLock = Any()
@Volatile private var cachedDevicePerformance: DevicePerformance? = null

fun getDevicePerformance(context: Context): DevicePerformance {
    cachedDevicePerformance?.let {
        return it
    }
    return synchronized(devicePerformanceLock) {
        cachedDevicePerformance
            ?: run {
                val appContext = context.applicationContext
                val installSource = appContext.getInstallSourceFromPackageManager()
                if (
                    installSource == InstallSource.PlayStore &&
                        isGooglePlayServicesAvailable(appContext)
                ) {
                    PlayServicesDevicePerformance(appContext)
                } else {
                    DefaultDevicePerformance()
                }
            }
                .also { cachedDevicePerformance = it }
    }
}

private fun isGooglePlayServicesAvailable(context: Context): Boolean {
    val availability = GoogleApiAvailabilityLight.getInstance()
    val resultCode = availability.isGooglePlayServicesAvailable(context)
    return resultCode == ConnectionResult.SUCCESS
}
