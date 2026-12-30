plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(21)

    jvm()
    iosSimulatorArm64()

    sourceSets {
        commonTest {
            // The fakes of the ports here, which the tests of the Android modules use too.
            kotlin.srcDir("src/testSupport/kotlin")
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}
