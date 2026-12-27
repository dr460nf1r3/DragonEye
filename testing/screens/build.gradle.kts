plugins {
    id("dragoneye.android.library.compose")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.testing.screens"
}

dependencies {
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)

    implementation(project(":core:ui"))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    // Lint refuses its classes for the JVM in a library, so each module with images has it at runtime.
    compileOnly(libs.roborazzi.compose)
    compileOnly(libs.roborazzi.core)
    compileOnly(libs.roborazzi.espresso)
    compileOnly(libs.androidx.compose.ui.test.junit4)
}
