plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.dizag.magnifier"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.dizag.magnifier"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += "arm64-v8a" }
    }

    // The models are read straight from the APK.
    androidResources { noCompress += "onnx" }
    // The native libraries come ready; there is no NDK here to strip them with.
    packaging { jniLibs { keepDebugSymbols += "**/*.so" } }

    // arm64 only on purpose: the recognition and the voice run on the phone.
    lint { disable += "ChromeOsAbiSupport" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":magnifier-core"))

    testImplementation(libs.kotlin.test.junit)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}
