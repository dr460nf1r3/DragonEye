import org.dr460nf1r3.dragoneye.buildlogic.library

// A module with screens. Its keys are saved with the back stack, so they need serialization.
plugins {
    id("dragoneye.android.library.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kover.reports.filters.excludes {
    // The keys only have constructors. A test in the module could only repeat them.
    classes("*.navigation.*Key", "*.navigation.*Key$*")
}

dependencies {
    "api"(library("androidx-navigation3-runtime"))
    "api"(library("kotlinx-serialization-core"))
    "implementation"(library("androidx-compose-runtime"))
}
