plugins {
    id("dragoneye.android.feature")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.settings"
}

kotlin.compilerOptions.optIn.addAll(
    "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
    "kotlinx.coroutines.ExperimentalCoroutinesApi",
)

dependencies {
    constraints {
        // An older core-ktx contains classes that core has since 1.20, so both must have the same version.
        implementation(libs.androidx.core.ktx)
    }

    api(project(":core:alerts"))
    api(project(":core:auth"))
    api(project(":core:backup"))
    api(project(":core:dashboard"))
    api(project(":core:kept"))
    api(project(":core:model"))
    api(project(":core:surface"))
    api(project(":core:ui"))
    api(project(":core:update"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:look"))
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.adaptive.navigation3)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.turbine)

    testRuntimeOnly(libs.roborazzi.compose)
    testRuntimeOnly(libs.roborazzi.espresso)
}
