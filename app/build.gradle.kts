plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.edutrack"
    compileSdk = 37

    // La firma release se configura desde gradle.properties locales (ignorados por Git)
    // o variables de entorno. Si no hay keystore, el APK/AAB queda sin firmar y el
    // build sigue funcionando en CI sin secretos.
    val releaseKeystorePath = providers.gradleProperty("edutrack.keystore.path")
        .orElse(providers.environmentVariable("EDUTRACK_KEYSTORE_PATH"))
        .orNull

    signingConfigs {
        create("release") {
            if (releaseKeystorePath != null) {
                storeFile = file(releaseKeystorePath)
                storePassword = providers.gradleProperty("edutrack.keystore.password")
                    .orElse(providers.environmentVariable("EDUTRACK_KEYSTORE_PASSWORD")).orNull
                keyAlias = providers.gradleProperty("edutrack.key.alias")
                    .orElse(providers.environmentVariable("EDUTRACK_KEY_ALIAS")).orNull
                keyPassword = providers.gradleProperty("edutrack.key.password")
                    .orElse(providers.environmentVariable("EDUTRACK_KEY_PASSWORD")).orNull
            }
        }
    }

    defaultConfig {
        applicationId = "com.edutrack"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            val localPropertiesProvider = providers.fileContents(
                rootProject.layout.projectDirectory.file("local.properties")
            ).asText.map { content ->
                content.lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.startsWith("firebaseEmulatorHost=") }
                    ?.substringAfter("firebaseEmulatorHost=")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: ""
            }
            val useFirebaseEmulators = providers.gradleProperty("useFirebaseEmulators")
                .map(String::toBoolean)
                .getOrElse(true)
            val firebaseEmulatorHost = providers.gradleProperty("firebaseEmulatorHost")
                .orElse(localPropertiesProvider.map { it.ifEmpty { "10.0.2.2" } })
                .getOrElse("10.0.2.2")

            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", useFirebaseEmulators.toString())
            buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"$firebaseEmulatorHost\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", "false")
            buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/license.txt"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/notice.txt"
            excludes += "META-INF/ASL2.0"
        }
    }
}

// AGP 9 built-in Kotlin: kotlinOptions -> kotlin.compilerOptions
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // AndroidX & Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Dependency Injection - Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Firebase (main modules, no -ktx artifacts)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.functions)
    implementation(libs.firebase.firestore)

    // Hardware & Scanner (CameraX, ML Kit, ZXing)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.google.mlkit.barcode.scanning)
    implementation(libs.zxing.core)

    // Location (GPS validation)
    implementation(libs.play.services.location)
    implementation(libs.osmdroid.android)

    // Excel Export
    implementation(libs.poi)
    implementation(libs.poi.ooxml)

    // Unit Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
