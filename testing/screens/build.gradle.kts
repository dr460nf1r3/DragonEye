plugins {
    id("dragoneye.android.library.compose")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.testing.screens"
}

dependencies {
    constraints {
        // An older core-ktx contains classes that core has since 1.20, so both must have the same version.
        implementation(libs.androidx.core.ktx)
    }

    api(libs.androidx.activity)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    api(libs.androidx.core)

    api(project(":core:model"))
    api(project(":core:ui"))

    implementation(libs.androidx.annotation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    // Lint refuses its classes for the JVM in a library, so each module with images has them at runtime.
    compileOnly(libs.robolectric)
    compileOnly(libs.roborazzi.compose)
    compileOnly(libs.roborazzi.core)
    compileOnly(libs.roborazzi.espresso)
    compileOnly(libs.androidx.compose.ui.test.junit4)
}
