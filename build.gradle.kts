// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    dependencies {
        // The Android plugin brings a Kotlin compiler of its own. This puts the one from the catalog in its place.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}