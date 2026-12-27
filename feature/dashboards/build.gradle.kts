plugins {
    id("dragoneye.android.library.compose")
    id("dragoneye.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.dashboards"
}

kotlin.compilerOptions.optIn.addAll(
    "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
    "kotlinx.coroutines.ExperimentalCoroutinesApi",
    "kotlinx.coroutines.FlowPreview",
)

kover.reports.filters.excludes {
    // The keys only have constructors. A test in this module could only repeat them.
    classes("*.navigation.*Key", "*.navigation.*Key$*")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(project(":core:ui"))
    api(libs.androidx.adaptive.layout)
    api(libs.androidx.compose.animation)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.androidx.navigation3.runtime)
    api(libs.kotlinx.serialization.core)

    implementation(project(":core:chart"))
    implementation(libs.androidx.adaptive.navigation3)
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
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.core)
}
