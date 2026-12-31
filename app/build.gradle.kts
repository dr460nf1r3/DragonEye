plugins {
    id("dragoneye.android.application")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.dr460nf1r3.dragoneye"

    defaultConfig {
        applicationId = "org.dr460nf1r3.dragoneye"
        versionName = "0.3.1"
    }

    buildFeatures.buildConfig = true

    flavorDimensions += "distribution"
    productFlavors {
        create("full") { dimension = "distribution" }
        create("foss") {
            dimension = "distribution"
            applicationIdSuffix = ".foss"
        }
    }
}

kotlin.compilerOptions.optIn.add("androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi")

tasks.check {
    // AGP lints one variant only.
    dependsOn("lintFullDebug", "lintFossDebug")
}

tasks.withType<Test>().configureEach {
    // ScriptedSetupTest reads the steps of these files.
    val root = layout.settingsDirectory
    inputs
        .files(root.file("scripts/e2e.sh"), root.dir("testing/baselineprofile/src/main/kotlin"))
        .withPropertyName("setupScripts")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    constraints {
        // An older core-ktx contains classes that core has since 1.20, so both must have the same version.
        implementation(libs.androidx.core.ktx)
    }

    implementation(project(":core:alerts"))
    implementation(project(":core:assistant"))
    implementation(project(":core:auth"))
    implementation(project(":core:backup"))
    implementation(project(":core:dashboard"))
    implementation(project(":core:device"))
    implementation(project(":core:health"))
    implementation(project(":core:kept"))
    implementation(project(":core:logs"))
    implementation(project(":core:look"))
    implementation(project(":core:model"))
    implementation(project(":core:notify"))
    implementation(project(":core:query"))
    implementation(project(":core:queryview"))
    implementation(project(":core:surface"))
    implementation(project(":core:transform"))
    implementation(project(":core:ui"))
    implementation(project(":core:update"))
    implementation(project(":core:wear"))
    implementation(project(":data:alertmanager"))
    implementation(project(":data:assistant"))
    implementation(project(":data:github"))
    implementation(project(":data:grafana"))
    implementation(project(":data:health"))
    implementation(project(":data:loki"))
    implementation(project(":data:news"))
    implementation(project(":data:prometheus"))
    implementation(project(":data:relay"))
    implementation(project(":feature:alerts"))
    implementation(project(":feature:assistant"))
    implementation(project(":feature:dashboards"))
    implementation(project(":feature:health"))
    implementation(project(":feature:history"))
    implementation(project(":feature:logs"))
    implementation(project(":feature:notifications"))
    implementation(project(":feature:query"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:silences"))
    implementation(project(":push:notifications"))
    implementation(project(":push:unifiedpush"))
    implementation(project(":push:work"))
    implementation(project(":offline"))
    implementation(project(":surface"))
    implementation(project(":update"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.adaptive)
    implementation(libs.androidx.adaptive.layout)
    implementation(libs.androidx.adaptive.navigation3)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.biometric.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.savedstate)
    implementation(libs.androidx.window.core)
    implementation(libs.androidx.work.runtime)
    implementation(libs.jspecify)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)

    "fullImplementation"(project(":push:fcm"))
    "fullImplementation"(project(":wear:phone"))

    baselineProfile(project(":testing:baselineprofile"))

    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.startup)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
    testImplementation(libs.robolectric)

    testRuntimeOnly(libs.roborazzi.compose)
}
