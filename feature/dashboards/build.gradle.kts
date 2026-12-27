plugins {
    id("dragoneye.android.library.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.dashboards"
}

kover.reports.filters.excludes {
    // The keys only have constructors. A test in this module could only repeat them.
    classes("*.navigation.*Key", "*.navigation.*Key$*")
}

dependencies {
    api(libs.androidx.navigation3.runtime)
    api(libs.kotlinx.serialization.core)

    implementation(libs.androidx.compose.runtime)
}
