rootProject.name = "components"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include(
    ":action",
    ":all",
    ":annotations",
    ":combine",
    ":on-demand-feature",
    ":one-of",
    ":parallel",
    ":show-progress",
    ":test",
    ":try",
    ":try-again",
    ":uistate",
    ":update-loop",
    ":while-active",
)
