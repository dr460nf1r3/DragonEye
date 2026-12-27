plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.push.unifiedpush"
}

dependencies {
    api(project(":core:notify"))

    implementation(project(":core:model"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.unifiedpush) {
        exclude(group = "com.google.crypto.tink", module = "tink")
    }

    runtimeOnly(libs.tink.android)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.tink.android)
}
