plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.push.work"
}

dependencyAnalysis {
    issues {
        // The function `Operation.await` of WorkManager is inline, so its future is in our bytecode but not in our code.
        onUsedTransitiveDependencies { exclude("com.google.guava:listenablefuture") }
    }
}

dependencies {
    api(project(":core:alerts"))
    api(project(":core:model"))
    api(project(":core:notify"))
    api(libs.androidx.work.runtime)
    api(libs.kotlinx.coroutines.core)

    testImplementation(project(":testing:fakes"))
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}

// WorkManager has one instance for each process, and the one of a test class would stay for the next class.
tasks.withType<Test>().configureEach { forkEvery = 1 }
