plugins {
    id("dragoneye.android.library")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.update"
}

dependencyAnalysis {
    issues {
        // The function `Operation.await` of WorkManager is inline, so its future is in our bytecode but not in our code.
        onUsedTransitiveDependencies { exclude("com.google.guava:listenablefuture") }
    }
}

kotlin.compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")

dependencies {
    constraints {
        // An older core-ktx contains classes that core has since 1.20, so both must have the same version.
        implementation(libs.androidx.core.ktx)
    }

    api(project(":core:update"))
    api(libs.androidx.work.runtime)
    api(libs.kotlinx.coroutines.core)

    implementation(platform(libs.androidx.compose.bom))
    implementation(project(":core:ui"))
    implementation(libs.androidx.core)
    implementation(libs.jspecify)

    testImplementation(project(":core:model"))
    testImplementation(project(":testing:fakes"))
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
