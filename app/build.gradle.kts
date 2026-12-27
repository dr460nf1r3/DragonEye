plugins {
    id("dragoneye.android.application")
}

android {
    namespace = "org.dr460nf1r3.dragoneye"

    defaultConfig {
        applicationId = "org.dr460nf1r3.dragoneye"
        versionName = "0.1.0"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("full") { dimension = "distribution" }
        create("foss") { dimension = "distribution" }
    }
}

tasks.check {
    // AGP lints one variant only.
    dependsOn("lintFullDebug", "lintFossDebug")
}

dependencies {
    implementation(project(":core:ui"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.core)
}
