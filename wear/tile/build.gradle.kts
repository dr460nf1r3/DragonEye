plugins {
    id("dragoneye.android.library")
    id("dragoneye.screenshots")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.wear.tile"
}

dependencies {
    constraints {
        testImplementation(libs.androidx.test.espresso) {
            because("Roborazzi brings Espresso 3.5.1, which calls a method that Android 17 no longer has")
        }
    }

    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material3)

    // The module with the images of the watch leaves the versions of Compose to the plugin of a Compose module.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.wear.protolayout.expression)
    testImplementation(libs.androidx.wear.tiles.renderer)
    testImplementation(libs.guava)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.core)
    testRuntimeOnly(libs.roborazzi.espresso)
}
