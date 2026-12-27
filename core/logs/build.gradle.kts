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

    testImplementation(libs.junit)
}
