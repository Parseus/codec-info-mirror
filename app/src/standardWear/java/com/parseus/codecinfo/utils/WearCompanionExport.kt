@file:Suppress("UNUSED_PARAMETER")

package com.parseus.codecinfo.utils

import android.content.Context
import com.parseus.codecinfo.data.ExportPayload

suspend fun Context.isPhoneExportAvailable(): Boolean = false

suspend fun Context.sendExportToPhone(payload: ExportPayload): Boolean = false
