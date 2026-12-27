plugins {
    id("dragoneye.stack.test")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.serialization.core)

    implementation(libs.re2j)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)

    "stackTestImplementation"(project(":core:auth"))
    "stackTestImplementation"(project(":data:alertmanager"))
    "stackTestImplementation"(project(":data:relay"))
    "stackTestImplementation"(project(":testing:fakes"))
    "stackTestImplementation"(libs.kotlinx.coroutines.core)
    "stackTestImplementation"(libs.okhttp)
}
