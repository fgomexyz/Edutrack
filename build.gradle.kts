    buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        // AGP 9 has built-in Kotlin. Pinning KGP here selects Kotlin 2.4.21
        // for the compiler and for the Compose compiler plugin.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false

}
