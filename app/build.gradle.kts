plugins {
    alias(libs.plugins.agp)
    alias(libs.plugins.parcelize)
    alias(libs.plugins.serialization)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.parseus.codecinfo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 0
        }
    }
    defaultConfig {
        applicationId = "com.parseus.codecinfo"
        minSdk = 23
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
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")

            optimization.keepRules {
                ignoreFrom("androidx.core:core")
                ignoreFrom("androidx.recyclerview:recyclerview")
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
        localeFilters += listOf("en")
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            excludes += listOf("kotlin/**")
        }
        resources {
            excludes += listOf("kotlin/**", "**/*.kotlin_metadata", "META-INF/*.kotlin_module",
                         "META-INF/*.version")
        }
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
    metricsDestination = layout.buildDirectory.dir("compose_compiler")
    stabilityConfigurationFiles = listOf(rootProject.layout.projectDirectory.file("stability_config.conf"))
}

baselineProfile {
    dexLayoutOptimization = true
    saveInSrc = true
    
    warnings {
        disabledVariants = false
    }
}

kotlin {
    jvmToolchain(17)

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xannotation-default-target=param-property",
            "-Xjsr305=strict",
            "-Xemit-jvm-type-annotations",
            "-jvm-default=enable",
            "-Xjspecify-annotations=strict"
        )
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
            "androidx.tv.material3.ExperimentalTvMaterial3Api",
            "androidx.wear.compose.material3.ExperimentalWearMaterial3Api",
            "com.google.android.horologist.annotations.ExperimentalHorologistApi"
        )
    }
}

val nonFreeMobileImplementation: Configuration by configurations.creating
val standardMobileImplementation: Configuration by configurations.creating
val nonFreeTvImplementation: Configuration by configurations.creating

dependencies {
    implementation(libs.coroutines)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.activity)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.collection)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.performance)
    implementation(libs.androidx.datastore.okio)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.tracing)
    implementation(libs.androidx.window)

    implementation(libs.plumber.android)
    implementation(libs.okio)
    implementation(libs.serialization.json)

    debugImplementation(libs.leakcanary.android)

    "tvImplementation"(libs.androidx.tv.foundation)
    "tvImplementation"(libs.androidx.tv.material)

    nonFreeTvImplementation(libs.coroutines.play.services)
    nonFreeTvImplementation(libs.review)
    nonFreeTvImplementation(libs.review.ktx)

    "standardImplementation"(libs.hiddenapibypass)
    "nonFreeImplementation"(libs.androidx.core.performance.play.services)
    "nonFreeImplementation"(libs.play.services.basement)

    "mobileImplementation"(libs.androidx.browser)
    "mobileImplementation"(libs.androidx.core.splashscreen)
    "mobileImplementation"(libs.androidx.draganddrop)

    "wearImplementation"(libs.androidx.constraintlayout)
    "wearImplementation"(libs.androidx.core.splashscreen)
    "wearImplementation"(libs.androidx.viewpager2)
    "wearImplementation"(libs.androidx.wear)
    "wearImplementation"(libs.androidx.wear.compose.foundation)
    "wearImplementation"(libs.androidx.wear.compose.material3)
    "wearImplementation"(libs.androidx.wear.compose.navigation)
    "wearImplementation"(libs.androidx.wear.compose.ui.tooling)
    "wearImplementation"(libs.androidx.wear.input)
    "wearImplementation"(libs.androidx.wear.protolayout)
    "wearImplementation"(libs.androidx.wear.protolayout.material3)
    "wearImplementation"(libs.androidx.wear.tiles)
    "wearImplementation"(libs.horologist.compose.layout)
    "wearImplementation"(libs.horologist.compose.material)
    "wearImplementation"(libs.material)

    nonFreeMobileImplementation(libs.coroutines.play.services)
    nonFreeMobileImplementation(libs.app.update)
    nonFreeMobileImplementation(libs.app.update.ktx)
    nonFreeMobileImplementation(libs.review)
    nonFreeMobileImplementation(libs.review.ktx)

    "baselineProfile"(project(":baselineprofile"))
}