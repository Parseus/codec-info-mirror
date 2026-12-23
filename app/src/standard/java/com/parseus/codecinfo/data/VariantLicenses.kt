package com.parseus.codecinfo.data

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf

val VARIANT_LIBRARIES: ObjectList<Library> =
    mutableObjectListOf<Library>().apply {
        addAll(COMMON_LIBRARIES)
        add(
            Library(
                "AndroidHiddenApiBypass",
                "https://github.com/LSPosed/AndroidHiddenApiBypass",
                LicenseType.APACHE2,
            )
        )
    }
