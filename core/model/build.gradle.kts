plugins {
    id("dragoneye.jvm.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kover.reports.filters.excludes {
    // These types only have constructors. A test in this module could only repeat them.
    classes("*.Outcome$*", "*.StackError$*")
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
}
