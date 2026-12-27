plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.push.fcm"
}

dependencies {
    constraints {
        implementation(libs.androidx.core.ktx) {
            because("Firebase brings an old core-ktx with classes that core has since 1.20")
        }
    }

    api(project(":core:model"))
    api(project(":core:notify"))

    implementation(libs.androidx.core)
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
