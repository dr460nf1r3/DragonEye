plugins {
    id("dragoneye.android.feature")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.assistant"
}

kotlin.compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")

dependencies {
    api(project(":core:assistant"))
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(project(":core:ui"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:alerts"))
    implementation(project(":core:look"))
    implementation(project(":core:notify"))
    implementation(project(":core:query"))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":core:health"))
    testImplementation(project(":core:logs"))
    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
    testRuntimeOnly(libs.roborazzi.espresso)
}
