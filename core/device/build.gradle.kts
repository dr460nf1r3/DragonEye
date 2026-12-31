plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.device"
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:assistant"))
    api(project(":core:auth"))
    api(project(":core:backup"))
    api(project(":core:dashboard"))
    api(project(":core:kept"))
    api(project(":core:logs"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":core:query"))
    api(project(":core:surface"))
    api(project(":core:update"))

    implementation(libs.androidx.core)
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.datastore.tink)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.tink.android)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.okhttp)
    testImplementation(libs.okhttp.tls)
    testImplementation(libs.robolectric)
}
