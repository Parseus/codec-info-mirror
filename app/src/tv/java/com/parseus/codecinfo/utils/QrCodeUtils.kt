package com.parseus.codecinfo.utils

import io.nayuki.qrcodegen.DataTooLongException
import io.nayuki.qrcodegen.QrCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** @return null if [text] doesn't fit in a single QR code */
suspend fun createQrCode(text: String): QrCode? =
    withContext(Dispatchers.Default) {
        try {
            // Error correction is raised automatically if it doesn't make the code any bigger.
            QrCode.encodeText(text, QrCode.Ecc.LOW)
        } catch (_: DataTooLongException) {
            null
        }
    }
