plugins {
    id("dragoneye.stack.test")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)
    api(libs.okhttp)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.coroutines)
    implementation(libs.okhttp.tls)

    "stackTestImplementation"(libs.kotlinx.coroutines.core)
    "stackTestImplementation"(libs.kotlinx.serialization.json)
}
