plugins {
    id("dragoneye.android.library.compose")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.queryview"
}

dependencies {
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(project(":core:query"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)

    implementation(project(":core:chart"))
    implementation(project(":core:look"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.kotlinx.serialization.json)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
}
