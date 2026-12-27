plugins {
    id("dragoneye.android.library.compose")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.ui"
}

dependencies {
    api(libs.androidx.compose.runtime)
    api(libs.androidx.navigation3.runtime)

    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.androidx.compose.animation.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
