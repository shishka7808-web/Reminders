plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Backdrop 2 artifacts are compiled with Kotlin 2.4 (metadata 2.4.0) while
// AGP 9.5.3 bundles the KGP 2.2.10 compiler (reads up to 2.3.0). The
// metadata format is stable within the 2.x line, so skip the version gate
// instead of dragging the whole toolchain to a newer Kotlin.
kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

// Single source of truth for the app version: drives versionName, the launcher
// label ("Напоминания X.Y") and the staged APK file name (Reminders_X.Y.apk).
val appVersionName = "1.5"
val appVersionCode = 6

android {
    namespace = "com.reminders.app"
    // Android 16 migration: minSdk/targetSdk pinned to 36 (Android 16).
    // compileSdk 37.2: the Liquid Glass `backdrop` 2.0.2 library (io.github.kyant0)
    // and the Compose 1.13.0 it pulls in hard-require compiling against Android API
    // 37.2. Only the compile-time API surface widens; runtime behaviour on devices is
    // governed by minSdk/targetSdk, so the app still installs and runs on Android 16+.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.reminders.app"
        // minSdk 36: the app installs only on Android 16+ devices.
        minSdk = 36
        // targetSdk 36: opt into Android 16 behavior (enforced edge-to-edge,
        // predictive back, etc.). The app already handles all of them.
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        manifestPlaceholders["appName"] = "Напоминания $appVersionName"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/reminders-release.jks")
            storePassword = "reminders123"
            keyAlias = "reminders"
            keyPassword = "reminders123"
        }
    }

    buildTypes {
        debug {
            // Debug builds are signed with the release key so debug and release
            // APKs are interchangeable on a device: no signature conflicts
            // (INSTALL_FAILED_UPDATE_COMPATIBLE) when switching between them.
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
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
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation("androidx.work:work-runtime:2.10.2")
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.kotlinx.coroutines.android)

    // Backdrop (io.github.kyant0) — real Liquid Glass: backdrop sampling,
    // blur, lens refraction and vibrancy for the glass surfaces.
    implementation(libs.backdrop)

    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Stage the signed release APK as Releases/Reminders_<version>.apk.
tasks.register<Copy>("stageReleaseApk") {
    from(layout.buildDirectory.dir("outputs/apk/release"))
    include("app-release.apk")
    rename { "Reminders_${appVersionName}.apk" }
    into(rootProject.layout.projectDirectory.dir("Releases"))
}
tasks.matching { it.name.startsWith("assembleRelease") }.configureEach {
    finalizedBy("stageReleaseApk")
}
