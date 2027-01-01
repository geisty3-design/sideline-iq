import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val sdkChannel = providers.gradleProperty("sideline.sdkChannel").getOrElse("preview")
val pinnedBuildTools = providers.gradleProperty("sideline.buildTools").getOrElse("37.0.2")
val ciRunSeq = providers.gradleProperty("sideline.runNumber").getOrElse("1").toIntOrNull() ?: 1

val waveProps = Properties().apply {
    val waveFile = rootProject.file("wave.properties")
    if (waveFile.exists()) {
        waveFile.inputStream().use { load(it) }
    }
}
val currentWave = waveProps.getProperty("wave.number", "0").toIntOrNull() ?: 0
val majorUpgrade = waveProps.getProperty("wave.majorUpgrade", "0").toIntOrNull() ?: 0
val waveTitle = waveProps.getProperty("wave.title", "Foundation Release")
val githubRepo = waveProps.getProperty("wave.githubRepo", "geisty3-design/sideline-iq")

// Monotonic versionCode guarantees seamless in-place OTA APK upgrades across Waves 0 -> 100 without wiping Room DB
val computedVersionCode = 10_000 + (currentWave * 100) + (ciRunSeq.coerceIn(1, 99))
val computedVersionName = "1.${currentWave}.${ciRunSeq}-wave%03d".format(currentWave)

android {
    namespace = "com.sidelineiq.app"

    // Android 18 (API 38 Beta) Preview SDK with one-flag promotion to stable API 38 at Platform Stability
    when (sdkChannel) {
        "stable38" -> compileSdk = 38
        "local36" -> compileSdk = 36
        else -> compileSdkPreview = "Dev"
    }

    // Build-Tools Guardrail: pins 37.0.2 by default if 38.0.0-rc1 fails Gradle sync
    buildToolsVersion = pinnedBuildTools

    signingConfigs {
        create("ota") {
            storeFile = file("keystore/sideline-iq-ota.jks")
            storePassword = System.getenv("SIDELINE_KEYSTORE_PASS") ?: "sidelineiq2027"
            keyAlias = System.getenv("SIDELINE_KEY_ALIAS") ?: "sidelineiq_ota"
            keyPassword = System.getenv("SIDELINE_KEY_PASS") ?: "sidelineiq2027"
        }
    }

    defaultConfig {
        applicationId = "com.sidelineiq.app"
        minSdk = 36

        when (sdkChannel) {
            "stable38" -> targetSdk = 38
            "local36" -> targetSdk = 36
            else -> targetSdkPreview = "Dev"
        }

        versionCode = computedVersionCode
        versionName = computedVersionName

        buildConfigField("int", "CURRENT_WAVE", currentWave.toString())
        buildConfigField("int", "MAJOR_UPGRADE", majorUpgrade.toString())
        buildConfigField("String", "WAVE_TITLE", "\"${waveTitle.replace("\"", "'")}\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug {
            // Keep consistent applicationId + OTA signing key across GitHub Actions runners so every wave updates in-place!
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("ota")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("ota")
        }
    }

    // Java 21 bytecode target compatible with OpenJDK 25 ART runtime on Android 18
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        informational += setOf("MissingExplicitUriGrant")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
        )
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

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

    // CameraX 1.5+ ONLY — Zero deprecated android.hardware.Camera (Camera1 throws on API 38)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // On-device Tensor G5 OCR + Cloud Gemini Helium Structured JSON
    implementation(libs.google.mlkit.text.recognition)
    implementation(libs.squareup.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
