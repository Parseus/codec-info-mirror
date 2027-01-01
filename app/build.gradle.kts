@file:Suppress("AvoidDuplicateDependencies")

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    alias(libs.plugins.agp)
    alias(libs.plugins.parcelize)
    alias(libs.plugins.serialization)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dependency.analysis)
}

android {
    namespace = "com.parseus.codecinfo"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 2
            }
    }
    defaultConfig {
        applicationId = "com.parseus.codecinfo"
        minSdk = 24
        targetSdk = 37
        versionCode = 29
        versionName = "3.0.0"
    }
    buildTypes {
        getByName("debug") {
            versionNameSuffix = "-dev"
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            optimization {
                enable = true

                keepRules {
                    includeDefault = false
                    ignoreFrom("androidx.core:core")
                }
            }

            packaging {
                resources.excludes += "DebugProbesKt.bin"
            }
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true

        @Suppress("UnstableApiUsage")
        localeFilters += listOf("en", "b+en+001", "en-rCA", "pl")
    }

    bundle {
        language {
            @Suppress("UnstableApiUsage")
            enableSplit = false
        }
    }

    flavorDimensions += listOf("app", "platform")

    productFlavors {
        create("nonFree") {
            dimension = "app"

            dependenciesInfo {
                includeInApk = false
            }
        }

        create("standard") {
            dimension = "app"

            dependenciesInfo {
                includeInApk = false
            }
        }

        create("mobile") {
            dimension = "platform"
            versionCode = 10000 + (android.defaultConfig.versionCode ?: 0)
        }

        create("tv") {
            dimension = "platform"
            versionCode = 20000 + (android.defaultConfig.versionCode ?: 0)
        }

        create("wear") {
            dimension = "platform"
            versionCode = 30000 + (android.defaultConfig.versionCode ?: 0)
            minSdk = 26
        }
    }

    sourceSets {
        listOf("mobile", "tv").forEach { flavor ->
            getByName(flavor) {
                kotlin.directories.add("src/nonWear/java")
                res.directories.add("src/nonWear/res")
                assets.directories.add("src/nonWear/assets")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        jniLibs {
            excludes += listOf("kotlin/**")
        }
        resources {
            excludes +=
                listOf(
                    "kotlin/**",
                    "**/*.kotlin_metadata",
                    "META-INF/*.kotlin_module",
                    "META-INF/*.version",
                )
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        checkDependencies = true
        checkTestSources = true
        ignoreWarnings = false
        warningsAsErrors = false
        lintConfig = rootProject.file("config/lint/lint.xml")
    }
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

composeCompiler {
    if (providers.gradleProperty("composeCompilerReports").orNull.toBoolean()) {
        reportsDestination = layout.buildDirectory.dir("compose_compiler")
        metricsDestination = layout.buildDirectory.dir("compose_compiler")
    }
    stabilityConfigurationFiles.add(
        rootProject.layout.projectDirectory.file("stability_config.conf")
    )
}

baselineProfile {
    dexLayoutOptimization = true
    saveInSrc = true

    warnings {
        disabledVariants = false
    }
}

androidComponents {
    // The Baseline Profile plugin creates nonMinified build types with initWith(), which also
    // copies
    // `optimization.enable`, but it disables only `isMinifyEnabled`. R8 would then obfuscate the
    // app used
    // for generating profiles, so the rules wouldn't match the release build. This runs after the
    // plugin's callback.
    finalizeDsl { extension ->
        extension.buildTypes
            .matching { it.name.startsWith("nonMinified") }
            .configureEach { optimization.enable = false }
    }

    onVariants(selector().withFlavor("platform" to "mobile").withBuildType("debug")) { variant ->
        val resDir = "src/mobileDebug/res"
        variant.sources.res?.addStaticSourceDirectory(resDir)
    }

    onVariants(selector().withFlavor("platform" to "tv").withBuildType("debug")) { variant ->
        val resDir = "src/tvDebug/res"
        variant.sources.res?.addStaticSourceDirectory(resDir)
    }

    listOf("mobile", "tv").forEach { platform ->
        onVariants(selector().withFlavor("app" to "nonFree").withFlavor("platform" to platform)) {
            variant ->
            variant.sources.res?.addStaticSourceDirectory("src/nonFreeNonWear/res")
        }
    }
}

kotlin {
    jvmToolchain(25)

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xjsr305=strict",
            "-Xemit-jvm-type-annotations",
            "-jvm-default=enable",
        )
    }
}

// Opt-in markers from platform-specific dependencies are unresolved in the other platform flavors.
mapOf(
        "Mobile" to
            listOf(
                "androidx.compose.material3.ExperimentalMaterial3Api",
                "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
                "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
            ),
        "Tv" to
            listOf(
                "androidx.compose.material3.ExperimentalMaterial3Api",
                "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
                "androidx.tv.material3.ExperimentalTvMaterial3Api",
            ),
    )
    .forEach { (platform, markers) ->
        tasks
            .withType<KotlinJvmCompile>()
            .named { platform in it }
            .configureEach { compilerOptions.optIn.addAll(markers) }
    }

val nonFreeMobileImplementation = configurations.create("nonFreeMobileImplementation")
val nonFreeTvImplementation = configurations.create("nonFreeTvImplementation")
val nonFreeWearImplementation = configurations.create("nonFreeWearImplementation")
val nonFreeMobileDebugImplementation = configurations.create("nonFreeMobileDebugImplementation")
val standardMobileDebugImplementation = configurations.create("standardMobileDebugImplementation")
val standardWearDebugImplementation = configurations.create("standardWearDebugImplementation")

dependencies {
    implementation(libs.coroutines)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.activity)
    implementation(libs.androidx.collection)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.performance)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.okio)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.metrics.performance)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    runtimeOnly(libs.androidx.profileinstaller)
    runtimeOnly(libs.androidx.startup)
    implementation(libs.androidx.tracing)

    implementation(libs.materialkolor.core)
    runtimeOnly(libs.plumber.android)
    implementation(libs.okio)
    implementation(libs.serialization.json)

    debugRuntimeOnly(libs.leakcanary.android)

    "mobileImplementation"(libs.androidx.browser)
    "mobileImplementation"(libs.androidx.compose.material3)
    "mobileImplementation"(libs.androidx.compose.material3.adaptive)
    "mobileImplementation"(libs.androidx.compose.material3.adaptive.layout)
    "mobileImplementation"(libs.androidx.compose.material3.adaptive.navigation3)
    "mobileImplementation"(libs.androidx.glance)
    "mobileImplementation"(libs.androidx.glance.appwidget)
    "mobileImplementation"(libs.androidx.glance.material3)
    "mobileImplementation"(libs.androidx.window)
    "mobileImplementation"(libs.materialkolor.material3)

    "tvImplementation"(libs.androidx.compose.material3)
    "tvImplementation"(libs.androidx.navigationevent.compose)
    "tvImplementation"(libs.androidx.tv.material)
    "tvImplementation"(libs.qrcodegen)

    "wearImplementation"(libs.androidx.compose.remote.creation.compose)
    "wearImplementation"(libs.androidx.glance.wear)
    "wearImplementation"(libs.androidx.glance.wear.core)
    "wearImplementation"(libs.androidx.wear.compose.foundation)
    "wearImplementation"(libs.androidx.wear.compose.material3)
    "wearImplementation"(libs.androidx.wear.compose.navigation)
    "wearImplementation"(libs.androidx.wear.compose.remote.material3)
    "wearImplementation"(libs.androidx.wear.compose.ui.tooling)
    "wearImplementation"(libs.androidx.wear.core)
    "wearImplementation"(libs.androidx.wear.input)
    "wearImplementation"(libs.androidx.wear.protolayout)
    "wearImplementation"(libs.androidx.wear.protolayout.material3)
    "wearImplementation"(libs.androidx.wear.tiles)

    "standardImplementation"(libs.hiddenapibypass)
    "nonFreeImplementation"(libs.androidx.core.performance.play.services)
    "nonFreeImplementation"(libs.coroutines.play.services)
    "nonFreeImplementation"(libs.play.services.basement)

    nonFreeMobileImplementation(libs.app.update)
    nonFreeMobileImplementation(libs.play.services.wearable)
    nonFreeMobileImplementation(libs.review)

    nonFreeTvImplementation(libs.review)

    nonFreeWearImplementation(libs.androidx.concurrent.futures)
    nonFreeWearImplementation(libs.androidx.wear.remote.interactions)
    nonFreeWearImplementation(libs.play.services.wearable)

    standardMobileDebugImplementation(libs.androidx.glance.appwidget.preview)
    standardMobileDebugImplementation(libs.androidx.glance.preview)
    standardWearDebugImplementation(libs.androidx.glance.wear.tooling.preview)

    "baselineProfile"(project(":baselineprofile"))

    lintChecks(libs.slack.compose.lints)

    constraints {
        implementation(libs.androidx.core.ktx) {
            because(
                "core 1.20.0 merged core-ktx; align transitive core-ktx to avoid duplicate classes on the classpath"
            )
        }
        implementation(libs.androidx.versionedparcelable) {
            because(
                "1.2.1 avoids class initialization during unparceling for non-VersionedParcelable classes"
            )
        }
        implementation(libs.androidx.room.runtime) {
            because(
                "2.8.5 fixes Flow race conditions, auto-close deadlocks, and closed-database handling for WorkManager's WorkDatabase"
            )
        }
        implementation(libs.androidx.work.runtime) {
            because(
                "2.12.0 reduces PackageManagerService lock contention during WorkManager startup and raises minSdk to 24"
            )
        }
        "nonFreeImplementation"(libs.androidx.fragment) {
            because(
                "play-services-basement transitively requests fragment 1.1.0, which fails ActivityResult lint checks"
            )
        }
    }
}
