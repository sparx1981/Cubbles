buildscript {
    dependencies {
        // AGP has Kotlin built in; this keeps it on the same version as the Compose compiler.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
    }
}
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
