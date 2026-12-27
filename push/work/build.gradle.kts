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
    api(project(":core:model"))
    api(project(":core:notify"))
    api(libs.androidx.work.runtime)
    api(libs.kotlinx.coroutines.core)

    testImplementation(project(":core:alerts"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
