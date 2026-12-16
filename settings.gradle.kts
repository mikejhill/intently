pluginManagement {
    includeBuild("activity-workbench-build-logic")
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

rootProject.name = "activity-workbench"

// Pure Kotlin layers.
include(":activity-workbench-core-intent")
include(":activity-workbench-core-catalogue")
include(":activity-workbench-core-domain")
include(":activity-workbench-core-application")
include(":activity-workbench-core-testing")

// Android adapters that implement application ports.
include(":activity-workbench-data-storage")
include(":activity-workbench-platform-packages")
include(":activity-workbench-platform-launcher")
include(":activity-workbench-platform-shortcuts")

// Presentation.
include(":activity-workbench-feature-common")
include(":activity-workbench-feature-browse")
include(":activity-workbench-feature-editor")
include(":activity-workbench-feature-saved")

// Composition root.
include(":activity-workbench-app")

// Cross-module architecture rules.
include(":activity-workbench-architecture-tests")
