plugins {
    alias(libs.plugins.android.application)
}

// Not in git: tools/fetch-magnifier.sh puts them in place.
val modelFiles = mapOf(
    "ocr" to listOf("detection.onnx", "eslav.onnx", "eslav.txt", "latin.onnx", "latin.txt"),
    "voice" to listOf(
        "stress.onnx", "text.onnx", "decoder.onnx",
        "stress-pieces.txt", "symbols.txt", "acronyms.tsv", "number-stress.tsv", "latin-words.tsv",
    ),
).flatMap { (folder, files) -> files.map { "src/main/assets/$folder/$it" } }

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

    // What must be the same on the computer and on a phone is tested on both.
    sourceSets {
        listOf("test", "androidTest").forEach { getByName(it).kotlin.directories += "src/sharedTest/kotlin" }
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

// Compiled against the same versions of the libraries that go into the APK.
androidComponents {
    onVariants { variant ->
        variant.components.forEach { it.compileConfiguration.shouldResolveConsistentlyWith(variant.runtimeConfiguration) }
    }
}

dependencies {
    implementation(project(":magnifier-core"))
    implementation(libs.onnxruntime.android)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)

    testImplementation(libs.kotlin.test.junit)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}

val checkModelFiles = tasks.register("checkModelFiles") {
    val files = modelFiles.map { layout.projectDirectory.file(it).asFile }
    doLast {
        val missing = files.filterNot { it.isFile }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Missing model files:\n${missing.joinToString("\n")}\n" +
                    "Run tools/fetch-magnifier.sh <folder of the browser extension>.",
            )
        }
    }
}

tasks.named("preBuild") { dependsOn(checkModelFiles) }
