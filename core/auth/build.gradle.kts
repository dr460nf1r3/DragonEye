plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    api(project(":core:model"))
    api(libs.androidx.datastore.core)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)
    api(libs.okhttp)

    implementation(project(":core:backup"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.coroutines)
    implementation(libs.okio)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)

    "stackTestImplementation"(project(":testing:fakes"))
    "stackTestImplementation"(libs.kotlinx.serialization.json)
}
