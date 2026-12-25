package pl.parseus.baselineprofile

import androidx.test.platform.app.InstrumentationRegistry

// Passed from build.gradle.kts, so it always matches the application ID of the tested variant.
val APP_PACKAGE_NAME: String by lazy {
    InstrumentationRegistry.getArguments().getString("targetAppId")
        ?: error("targetAppId instrumentation argument is missing")
}

fun fullId(id: String) = "${APP_PACKAGE_NAME}:id/$id"
