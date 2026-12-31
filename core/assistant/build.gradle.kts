plugins {
    id("dragoneye.jvm.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:dashboard"))
    api(project(":core:health"))
    api(project(":core:logs"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":core:query"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)
    api(libs.kotlinx.serialization.json)

    testImplementation(project(":core:auth"))
    testImplementation(project(":core:kept"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
