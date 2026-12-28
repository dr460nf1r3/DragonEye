plugins {
    id("dragoneye.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.testing.baselineprofile"
    targetProjectPath = ":app"

    flavorDimensions += "distribution"
    productFlavors {
        create("full") { dimension = "distribution" }
        create("foss") { dimension = "distribution" }
    }
}

baselineProfile {
    useConnectedDevices = true
}

androidComponents {
    // The plugin adds this build type for benchmarks, and the project has none.
    beforeVariants(selector().withBuildType("benchmarkRelease")) { it.enable = false }
    onVariants { variant ->
        val loader = variant.artifacts.getBuiltArtifactsLoader()
        val applicationId = variant.testedApks.map { apks -> checkNotNull(loader.load(apks)).applicationId }
        variant.instrumentationRunnerArguments.put("applicationId", applicationId)
    }
}

dependencies {
    implementation(libs.androidx.benchmark.macro)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.monitor)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.junit)

    runtimeOnly(libs.androidx.test.runner)
}
