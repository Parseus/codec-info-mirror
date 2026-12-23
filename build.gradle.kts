plugins {
    alias(libs.plugins.agp) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.dependency.analysis)
    alias(libs.plugins.spotless)
}

buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin") {
            version { strictly(libs.versions.kotlin.get()) }
        }
    }
}

// Spotless is configured only here, so every file has exactly one formatter.
val ktfmtVersion = libs.versions.ktfmt.get()
val spotlessExcludes = arrayOf("**/build/**", "**/.gradle/**", "**/.kotlin/**", "**/.idea/**")

spotless {
    kotlin {
        target("**/*.kt")
        targetExclude(*spotlessExcludes)
        ktfmt(ktfmtVersion).kotlinlangStyle()
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude(*spotlessExcludes)
        ktfmt(ktfmtVersion).kotlinlangStyle()
    }
    // Markdown can contain significant trailing whitespace, so it only gets a final newline.
    format("markdown") {
        target("*.md", "docs/**/*.md")
        endWithNewline()
    }
    format("misc") {
        target(".gitignore", ".gitattributes", ".editorconfig", "gradle/*.toml", "**/*.pro")
        targetExclude(*spotlessExcludes)
        trimTrailingWhitespace()
        endWithNewline()
    }
}

// Spotless applies the base plugin, which already registers the clean task.
tasks.named<Delete>("clean") {
    delete(fileTree(rootProject.layout.buildDirectory))
}
