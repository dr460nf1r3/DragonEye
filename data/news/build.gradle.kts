plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
}

dependencies {
    api(project(":core:dashboard"))
    api(libs.okhttp)

    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.okhttp.coroutines)
    implementation(libs.okio)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)

    "stackTestImplementation"(libs.kotlinx.coroutines.test)
}
