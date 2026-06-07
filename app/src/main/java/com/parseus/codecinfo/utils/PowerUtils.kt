package com.parseus.codecinfo.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

fun Context.isBatterySaverActive(): Boolean {
    return getSystemService(PowerManager::class.java)?.isPowerSaveMode ?: false
}

@Composable
fun rememberBatterySaverActive(): Boolean {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(PowerManager::class.java) } ?: return false
    var isBatterySaverOn by remember { mutableStateOf(powerManager.isPowerSaveMode) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                isBatterySaverOn = powerManager.isPowerSaveMode
            }
        }

        context.registerReceiver(
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        )

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    return isBatterySaverOn
}
