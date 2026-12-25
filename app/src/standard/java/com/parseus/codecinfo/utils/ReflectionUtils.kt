package com.parseus.codecinfo.utils

import android.os.Build
import org.lsposed.hiddenapibypass.HiddenApiBypass
import org.lsposed.hiddenapibypass.LSPass

const val CAN_USE_REFLECTION_FOR_MCAPABILITIESINFO = true

fun disableApiBlacklistOnPie() {
    try {
        val signature = "Landroid/media/MediaCodecInfo\$CodecCapabilities"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            // LSPass will be blocked if core platform API restriction is enabled,
            // so use HiddenApiBypass to be safe.
            HiddenApiBypass.setHiddenApiExemptions(signature)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val result = LSPass.setHiddenApiExemptions(signature)
            if (!result) {
                HiddenApiBypass.setHiddenApiExemptions(signature)
            }
        }
    } catch (_: Throwable) {}
}
