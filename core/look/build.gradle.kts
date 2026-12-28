plugins {
    id("dragoneye.android.library")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.look"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(project(":core:alerts"))
    api(libs.androidx.compose.ui)

    implementation(libs.androidx.annotation)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
