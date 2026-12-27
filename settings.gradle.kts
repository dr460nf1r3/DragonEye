pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "dragoneye"

include(
    ":app",
    ":architecture-tests",
    ":core:auth",
    ":core:chart",
    ":core:dashboard",
    ":core:device",
    ":core:model",
    ":core:ui",
    ":data:grafana",
    ":data:prometheus",
    ":feature:dashboards",
    ":feature:settings",
    ":lint-rules",
    ":testing:fakes",
    ":testing:stack",
)
