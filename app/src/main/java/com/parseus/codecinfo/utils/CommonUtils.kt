package com.parseus.codecinfo.utils

import android.os.Build

const val HARDENED_FEATURE_POLICY =
    "accelerometer=(), " +
    "ambient-light-sensor=(), " +
    "autoplay=(), " +
    "battery=(), " +
    "camera=(), " +
    "clipboard-read=(), " +
    "clipboard-write=(), " +
    "display-capture=(), " +
    "document-domain=(), " +
    "encrypted-media=(), " +
    "fullscreen=(), " +
    "gamepad=(), " +
    "geolocation=(), " +
    "gyroscope=(), " +
    "hid=(), " +
    "idle-detection=(), " +
    "interest-cohort=(), " +
    "magnetometer=(), " +
    "microphone=(), " +
    "midi=(), " +
    "payment=(), " +
    "picture-in-picture=(), " +
    "publickey-credentials-get=(), " +
    "screen-wake-lock=(), " +
    "serial=(), " +
    "speaker-selection=(), " +
    "sync-xhr=(), " +
    "usb=(), " +
    "xr-spatial-tracking=()"

fun isContrastAvailable() = Build.VERSION.SDK_INT >= 34