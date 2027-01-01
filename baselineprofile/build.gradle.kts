import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.kotlin.android)
}

val sdkChannel = providers.gradleProperty("sideline.sdkChannel").getOrElse("stable38")
val requestedBuildTools = providers.gradleProperty("sideline.buildTools").getOrElse("38.0.0")

val sdkDirPath: String? = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
fun hasPlatform(api: String): Boolean =
    sdkDirPath != null && file("$sdkDirPath/platforms/android-$api").exists()
fun resolveBuildTools(preferred: String): String {
    if (sdkDirPath == null) return preferred
    for (candidate in listOf(preferred, "38.0.0", "37.0.2", "36.0.0", "35.0.0")) {
        if (file("$sdkDirPath/build-tools/$candidate").exists()) return candidate
    }
    return preferred
}

android {
    namespace = "com.sidelineiq.baselineprofile"

    when {
        sdkChannel == "stable38" && (sdkDirPath == null || hasPlatform("38")) -> compileSdk = 38
        sdkChannel == "preview" && (sdkDirPath == null || hasPlatform("Dev")) -> compileSdkPreview = "Dev"
        else -> compileSdk = 36
    }

    buildToolsVersion = resolveBuildTools(requestedBuildTools)

    defaultConfig {
        minSdk = 36
        when {
            sdkChannel == "stable38" && (sdkDirPath == null || hasPlatform("38")) -> targetSdk = 38
            sdkChannel == "preview" && (sdkDirPath == null || hasPlatform("Dev")) -> targetSdkPreview = "Dev"
            else -> targetSdk = 36
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
