plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:kept"))
    api(project(":core:logs"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)
    api(libs.kotlinx.serialization.json)

    testImplementation(project(":core:auth"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    "stackTestImplementation"(project(":core:auth"))
    "stackTestImplementation"(project(":core:query"))
    "stackTestImplementation"(project(":core:transform"))
    "stackTestImplementation"(project(":data:grafana"))
    "stackTestImplementation"(project(":data:loki"))
    "stackTestImplementation"(project(":data:prometheus"))
    "stackTestImplementation"(project(":testing:fakes"))
}
