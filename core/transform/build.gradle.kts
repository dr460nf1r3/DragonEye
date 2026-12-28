plugins {
    id("dragoneye.jvm.library")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:dashboard"))
    implementation(project(":core:model"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
