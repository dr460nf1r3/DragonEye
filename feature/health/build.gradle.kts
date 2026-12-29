plugins {
    id("dragoneye.android.feature")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.health"
}

kotlin.compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")

dependencies {
    api(project(":core:health"))
    api(project(":core:kept"))
    api(project(":core:model"))
    api(project(":core:ui"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)

    implementation(project(":core:look"))
    implementation(project(":core:alerts"))
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.core)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":core:auth"))
    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
}
