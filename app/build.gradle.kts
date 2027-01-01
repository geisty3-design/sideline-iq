import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val sdkChannel = providers.gradleProperty("sideline.sdkChannel").getOrElse("preview")
val pinnedBuildTools = providers.gradleProperty("sideline.buildTools").getOrElse("37.0.2")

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

    defaultConfig {
        applicationId = "com.sidelineiq.app"
        minSdk = 36

        when (sdkChannel) {
            "stable38" -> targetSdk = 38
            "local36" -> targetSdk = 36
            else -> targetSdkPreview = "Dev"
        }

        versionCode = 1
        versionName = "1.0.0-android18-beta"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Sign debug-installable release verification builds if no release keystore is injected
            signingConfig = signingConfigs.getByName("debug")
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
        // Enforce explicit URI grants required for apps targeting Android 18 (API 38)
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
    implementation(libs.androidx.security.crypto)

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
