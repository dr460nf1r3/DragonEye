plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.wear.phone"
}

dependencies {
    constraints {
        // An older core-ktx contains classes that core has since 1.20, so both must have the same version.
        implementation(libs.androidx.core.ktx)
    }

    api(project(":core:surface"))
    api(project(":core:wear"))
    api(libs.kotlinx.coroutines.core)

    implementation(project(":core:alerts"))
    implementation(project(":core:model"))
    implementation(libs.androidx.startup)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.wearable)

    testImplementation(project(":core:notify"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
