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
    ":core:alerts",
    ":core:assistant",
    ":core:auth",
    ":core:backup",
    ":core:chart",
    ":core:dashboard",
    ":core:device",
    ":core:diagram",
    ":core:health",
    ":core:kept",
    ":core:lezer",
    ":core:logs",
    ":core:logview",
    ":core:look",
    ":core:model",
    ":core:notify",
    ":core:query",
    ":core:queryview",
    ":core:surface",
    ":core:transform",
    ":core:ui",
    ":core:update",
    ":core:variableview",
    ":core:wear",
    ":data:alertmanager",
    ":data:assistant",
    ":data:github",
    ":data:grafana",
    ":data:health",
    ":data:loki",
    ":data:news",
    ":data:prometheus",
    ":data:relay",
    ":feature:alerts",
    ":feature:assistant",
    ":feature:dashboards",
    ":feature:health",
    ":feature:history",
    ":feature:logs",
    ":feature:notifications",
    ":feature:query",
    ":feature:settings",
    ":feature:silences",
    ":lint-rules",
    ":offline",
    ":push:fcm",
    ":push:notifications",
    ":push:unifiedpush",
    ":push:work",
    ":relay",
    ":surface",
    ":testing:baselineprofile",
    ":testing:fakes",
    ":testing:screens",
    ":testing:stack",
    ":update",
    ":wear:app",
    ":wear:phone",
    ":wear:tile",
    ":wear:watch",
)
