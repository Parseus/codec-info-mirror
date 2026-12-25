package com.parseus.codecinfo.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun Context.isBatterySaverActive(): Boolean {
    return getSystemService(PowerManager::class.java)?.isPowerSaveMode ?: false
}

/** Whether speculative work (e.g. prefetching) should be skipped to save power or reduce heat. */
fun Context.shouldLimitBackgroundWork(): Boolean {
    val powerManager = getSystemService(PowerManager::class.java) ?: return false
    return powerManager.isPowerSaveMode ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            powerManager.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE)
}

/**
 * Shares a single receiver between all observers, as every registration is a binder call to the
 * system (e.g. each shimmer of a skeleton screen would register its own one otherwise).
 *
 * The value is updated only while it's observed, so [acquire] and [release] have to be called on
 * the main thread.
 */
internal object BatterySaverMonitor {
    private var state: MutableState<Boolean>? = null
    private var isStale = false
    private var observers = 0
    private var receiver: BroadcastReceiver? = null

    val isObservedActive: Boolean
        get() = state?.value == true

    fun isActive(context: Context): Boolean {
        // The state is always read, so its changes are observed once the receiver is registered.
        val value = getState(context).value
        return if (isStale) context.isBatterySaverActive() else value
    }

    fun acquire(context: Context) {
        if (observers++ > 0) return

        val appContext = context.applicationContext
        val state = getState(appContext)
        if (isStale) {
            state.value = appContext.isBatterySaverActive()
            isStale = false
        }

        receiver =
            object : BroadcastReceiver() {
                    override fun onReceive(receiverContext: Context, intent: Intent?) {
                        state.value = receiverContext.isBatterySaverActive()
                    }
                }
                .also {
                    ContextCompat.registerReceiver(
                        appContext,
                        it,
                        IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                        ContextCompat.RECEIVER_NOT_EXPORTED,
                    )
                }
    }

    fun release(context: Context) {
        if (--observers > 0) return

        receiver?.let { context.applicationContext.unregisterReceiver(it) }
        receiver = null
        isStale = true
    }

    private fun getState(context: Context): MutableState<Boolean> =
        state ?: mutableStateOf(context.isBatterySaverActive()).also { state = it }
}

@Composable
fun rememberBatterySaverActive(): Boolean {
    val context = LocalContext.current

    DisposableEffect(context) {
        BatterySaverMonitor.acquire(context)
        onDispose { BatterySaverMonitor.release(context) }
    }

    return BatterySaverMonitor.isActive(context)
}
