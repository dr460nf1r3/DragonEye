plugins {
    id("dragoneye.android.library.compose")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.diagram"
}

dependencies {
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)

    implementation(project(":core:chart"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.collection)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
}
