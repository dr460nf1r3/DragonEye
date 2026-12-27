plugins {
    id("dragoneye.android.library")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.core.look"
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
