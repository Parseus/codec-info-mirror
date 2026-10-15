package com.parseus.codecinfo.data

import androidx.collection.ObjectList
import androidx.collection.objectListOf

val WEAR_LIBRARIES: ObjectList<Library> = objectListOf(
    Library("Android Jetpack", "https://developer.android.com/jetpack", LicenseType.APACHE2),
    Library("Kotlin", "https://github.com/JetBrains/kotlin", LicenseType.APACHE2),
    Library("Kotlin Coroutines", "https://github.com/Kotlin/kotlinx.coroutines", LicenseType.APACHE2),
    Library("Kotlin Serialization", "https://github.com/Kotlin/kotlinx.serialization", LicenseType.APACHE2),
    Library("LeakCanary", "https://github.com/square/leakcanary", LicenseType.APACHE2),
    Library("Okio", "https://github.com/lysine-dev/okio", LicenseType.APACHE2)
)
