plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.push.notifications"
}

dependencies {
    api(project(":core:model"))
    api(project(":core:notify"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(project(":core:alerts"))
    implementation(project(":core:ui"))
    implementation(project(":core:look"))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core)
    implementation(libs.jspecify)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
