import dev.detekt.gradle.Detekt
import org.dr460nf1r3.dragoneye.buildlogic.GoogleFreeTask
import org.dr460nf1r3.dragoneye.buildlogic.librariesOf

plugins {
    id("dragoneye.application.base")
    id("dragoneye.android.compose")
    id("androidx.baselineprofile")
}

baselineProfile {
    // Both flavors have the same code on the way to the first dashboard, so they share one profile.
    mergeIntoMain = true
    warnings.disabledVariants = false
}

androidComponents {
    // The plugin adds this build type for benchmarks, and the project has none.
    beforeVariants(selector().withBuildType("benchmarkRelease")) { it.enable = false }
    onVariants(selector().withFlavor("distribution" to "foss")) { variant ->
        val check =
            tasks.register<GoogleFreeTask>("check${variant.name.replaceFirstChar(Char::uppercase)}IsGoogleFree") {
                libraries = librariesOf(variant.runtimeConfiguration)
            }
        tasks.named("check") { dependsOn(check) }
    }
}

// These also have the tests of one flavor.
tasks.withType<Detekt>().named { it.endsWith("UnitTest") }.configureEach {
    config.from(isolated.rootProject.projectDirectory.file("config/detekt/other-tests.yml"))
}
