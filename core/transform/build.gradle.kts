plugins {
    id("dragoneye.jvm.library")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
