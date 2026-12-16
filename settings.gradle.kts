pluginManagement {
    includeBuild("intently-build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "intently"

// Pure Kotlin layers.
include(":intently-core-intent")
include(":intently-core-catalogue")
include(":intently-core-domain")
include(":intently-core-application")
include(":intently-core-testing")

// Android adapters that implement application ports.
include(":intently-data-storage")
include(":intently-platform-packages")
include(":intently-platform-launcher")
include(":intently-platform-shortcuts")

// Presentation.
include(":intently-feature-common")
include(":intently-feature-browse")
include(":intently-feature-editor")
include(":intently-feature-saved")

// Composition root.
include(":intently-app")

// Cross-module architecture rules.
include(":intently-architecture-tests")
