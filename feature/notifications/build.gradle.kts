plugins {
    id("dragoneye.android.feature")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.notifications"
}

kotlin.compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")

dependencies {
    api(project(":core:alerts"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(project(":core:surface"))
    api(project(":core:ui"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:look"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":core:auth"))
    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.lifecycle.runtime)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
    testRuntimeOnly(libs.roborazzi.espresso)
}
