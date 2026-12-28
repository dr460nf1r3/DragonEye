plugins {
    id("dragoneye.stack.test")
    id("dragoneye.hilt.jvm")
}

dependencies {
    api(project(":core:dashboard"))
    api(libs.kotlinx.coroutines.core)
    api(libs.okhttp)

    implementation(project(":core:model"))
    implementation(libs.okhttp.coroutines)
    implementation(libs.okio)
    implementation(libs.xmlutil.core)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)

    "stackTestImplementation"(libs.kotlinx.coroutines.test)
}
