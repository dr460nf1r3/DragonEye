plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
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

    api(project(":core:look"))
    api(project(":core:wear"))

    implementation(project(":core:alerts"))
    implementation(project(":core:model"))
    implementation(libs.androidx.annotation)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.wear.complications)
    implementation(libs.androidx.wear.complications.data)
    implementation(libs.androidx.wear.complications.source)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.expression)
    implementation(libs.androidx.wear.protolayout.material3)
    implementation(libs.androidx.wear.tiles)
    implementation(libs.kotlinx.coroutines.core)

    // The module with the images of the watch leaves the versions of Compose to the plugin of a Compose module.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.wear.complications.rendering)
    testImplementation(libs.androidx.wear.protolayout.testing)
    testImplementation(libs.androidx.wear.tiles.renderer)
    testImplementation(libs.guava)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.core)
    testRuntimeOnly(libs.roborazzi.espresso)
}
