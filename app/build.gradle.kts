plugins {
    alias(libs.plugins.android.application)
}

// Neither is in git: tools/fetch-speech.sh puts them in place.
val sherpaLibrary = "libs/sherpa-onnx-static-link-onnxruntime-2.0.4.aar"
val speechFiles = listOf(sherpaLibrary) + listOf("speech", "speech-latin").flatMap { model ->
    listOf("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt")
        .map { "src/main/assets/$model/$it" }
}

android {
    namespace = "io.github.dizag.trackpad"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "io.github.dizag.trackpad"
        minSdk = 29
        targetSdk = 37
        versionCode = 5
        versionName = "0.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += "arm64-v8a" }
    }

    sourceSets.getByName("test").kotlin.directories += rootDir.resolve("shared/src/testSupport/kotlin").path

    // The models are read straight from the APK.
    androidResources { noCompress += "onnx" }
    // The native libraries come ready; there is no NDK here to strip them with.
    packaging {
        jniLibs {
            keepDebugSymbols += "**/*.so"
            // Not shipped, but two libraries bring the same file for it. For arm64 that would rightly stop the build.
            excludes += "lib/x86/*.so"
        }
    }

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

/** Puts the notice and the licence texts of the repository among the assets, so that the APK carries them. */
abstract class CollectLicenses : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val notice: RegularFileProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val texts: DirectoryProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun collect() {
        files.sync {
            from(notice)
            from(texts) { into("licenses") }
            into(assets)
        }
    }
}

val collectLicenses = tasks.register<CollectLicenses>("collectLicenses") {
    notice = rootProject.layout.projectDirectory.file("NOTICE.md")
    texts = rootProject.layout.projectDirectory.dir("licenses")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(collectLicenses, CollectLicenses::assets)
        // Compiled against the same versions of the libraries that go into the APK.
        variant.components.forEach { it.compileConfiguration.shouldResolveConsistentlyWith(variant.runtimeConfiguration) }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":core"))
    implementation(project(":magnifier"))
    implementation(files(sherpaLibrary))

    testImplementation(libs.kotlin.test.junit)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.junit)
}

val checkSpeechFiles = tasks.register("checkSpeechFiles") {
    val files = speechFiles.map { layout.projectDirectory.file(it).asFile }
    doLast {
        val missing = files.filterNot { it.isFile }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Missing speech files:\n${missing.joinToString("\n")}\n" +
                    "Run tools/fetch-speech.sh <Bulgarian model folder> <shared model folder>.",
            )
        }
    }
}

tasks.named("preBuild") { dependsOn(checkSpeechFiles) }
