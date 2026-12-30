plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:logs"))
    api(project(":core:model"))
    api(project(":core:query"))
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:alerts"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    "stackTestImplementation"(project(":core:alerts"))
    "stackTestImplementation"(project(":testing:fakes"))
    "stackTestImplementation"(libs.okhttp)
}
