plugins {
    id("dragoneye.android.library.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.ui"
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
    api(project(":core:kept"))
    api(project(":core:look"))
    api(project(":core:model"))
    api(project(":core:update"))
    api(libs.androidx.compose.animation)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    api(libs.androidx.navigation3.runtime)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.core)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.adaptive.navigation3)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation3.ui)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":core:auth"))
    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.core)

    testRuntimeOnly(libs.roborazzi.espresso)
}
