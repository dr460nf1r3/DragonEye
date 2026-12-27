plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:lezer"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.core)
    testImplementation(libs.kotlinx.serialization.json)
}
