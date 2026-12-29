plugins {
    id("dragoneye.stack.test")
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:auth"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":testing:fakes"))
    api(libs.kotlinx.coroutines.core)
    api(libs.okhttp)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp.coroutines)
    implementation(libs.okhttp.tls)
    implementation(libs.tink.webpush)

    "stackTestImplementation"(libs.kotlinx.coroutines.core)
    "stackTestImplementation"(libs.kotlinx.serialization.json)
}
