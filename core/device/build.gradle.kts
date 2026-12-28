plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.device"
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:kept"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":core:query"))
    api(project(":core:surface"))

    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.datastore.tink)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.tink.android)

    testImplementation(project(":core:alerts"))
    testImplementation(project(":core:dashboard"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.tls)
    testImplementation(libs.robolectric)
}
