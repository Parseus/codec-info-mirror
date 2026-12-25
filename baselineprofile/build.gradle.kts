import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity

plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dependency.analysis)
}

android {
    namespace = "pl.parseus.baselineprofile"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    defaultConfig {
        minSdk = 28
        targetSdk = 37

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    targetProjectPath = ":app"

    flavorDimensions += listOf("app", "platform")
    productFlavors {
        create("nonFree") { dimension = "app" }
        create("standard") { dimension = "app" }
        create("mobile") { dimension = "platform" }
        create("tv") { dimension = "platform" }
        create("wear") { dimension = "platform" }
    }
}

kotlin {
    jvmToolchain(25)
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    ignoreFailures = false
    failOnSeverity = FailOnSeverity.Error
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    baseline = file("detekt-baseline.xml")
}

// Baseline IDs are signature-based, not variant-specific, so all variants share a single
// baseline: a union of the detekt-baseline-<variant>.xml files created by detektBaseline* tasks.
tasks.withType<Detekt>().configureEach {
    baseline = layout.projectDirectory.file("detekt-baseline.xml")
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

androidComponents {
    onVariants { v ->
        val artifactsLoader = v.artifacts.getBuiltArtifactsLoader()
        v.instrumentationRunnerArguments.put(
            "targetAppId",
            v.testedApks.map { artifactsLoader.load(it)?.applicationId },
        )
    }
}
