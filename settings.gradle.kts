pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
    // It is in the same artifact as the plugin for applications, so nothing more has to be downloaded for it.
    resolutionStrategy.eachPlugin {
        if (requested.id.id == "com.android.library") {
            useModule("com.android.tools.build:gradle:${requested.version}")
        }
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "trackpad"

include(":shared", ":core", ":app", ":magnifier-core", ":magnifier")
