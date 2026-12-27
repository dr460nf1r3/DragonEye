plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:lezer"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.core)
    testImplementation(libs.kotlinx.serialization.json)
}
