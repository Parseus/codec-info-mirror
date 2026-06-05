package com.parseus.data

import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import com.parseus.codecinfo.data.Library
import com.parseus.codecinfo.data.LicenseType
import com.parseus.codecinfo.data.WEAR_LIBRARIES

val VARIANT_LIBRARIES: ObjectList<Library> = mutableObjectListOf<Library>().apply {
    addAll(WEAR_LIBRARIES)
    add(Library("AndroidHiddenApiBypass", "https://github.com/LSPosed/AndroidHiddenApiBypass", LicenseType.APACHE2))
}
