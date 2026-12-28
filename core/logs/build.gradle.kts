plugins {
    id("dragoneye.stack.test")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)

    implementation(project(":core:lezer"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    "stackTestImplementation"(project(":core:auth"))
    "stackTestImplementation"(project(":data:alertmanager"))
    "stackTestImplementation"(project(":data:loki"))
    "stackTestImplementation"(project(":testing:fakes"))
}
