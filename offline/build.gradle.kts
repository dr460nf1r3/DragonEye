plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.offline"
}

dependencyAnalysis {
    issues {
        // The function `Operation.await` of WorkManager is inline, so its future is in our bytecode but not in our code.
        onUsedTransitiveDependencies { exclude("com.google.guava:listenablefuture") }
    }
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:kept"))
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)

    implementation(libs.androidx.work.runtime)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.core)
    testImplementation(libs.robolectric)
}

// WorkManager has one instance for each process, and the one of a test class would stay for the next class.
tasks.withType<Test>().configureEach { forkEvery = 1 }
