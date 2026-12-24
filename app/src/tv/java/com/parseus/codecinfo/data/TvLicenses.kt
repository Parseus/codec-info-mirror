package com.parseus.codecinfo.data

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf

val TV_LIBRARIES: ObjectList<Library> =
    mutableObjectListOf<Library>().apply {
        addAll(VARIANT_LIBRARIES)
        add(
            Library(
                "QR Code generator library (Project Nayuki)",
                "https://www.nayuki.io/page/qr-code-generator-library",
                LicenseType.MIT,
            )
        )
        add(IBM_PLEX_FONTS)
    }
