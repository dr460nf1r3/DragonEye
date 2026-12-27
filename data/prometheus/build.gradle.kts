plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:health"))
    api(project(":core:model"))
    api(project(":core:query"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    "stackTestImplementation"(project(":testing:fakes"))
}
