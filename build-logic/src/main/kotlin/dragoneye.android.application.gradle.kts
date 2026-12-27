import com.android.build.api.artifact.SingleArtifact
import org.dr460nf1r3.dragoneye.buildlogic.FlavorsSideBySide
import org.dr460nf1r3.dragoneye.buildlogic.GoogleFreeTask
import org.dr460nf1r3.dragoneye.buildlogic.StaticShortcuts
import org.dr460nf1r3.dragoneye.buildlogic.TARGET_SDK
import org.dr460nf1r3.dragoneye.buildlogic.configureAndroid
import org.dr460nf1r3.dragoneye.buildlogic.librariesOf
import org.dr460nf1r3.dragoneye.buildlogic.versionCodeOf

plugins {
    id("com.android.application")
    id("dragoneye.quality")
    id("dragoneye.android.compose")
    id("dragoneye.hilt")
    id("androidx.baselineprofile")
}

baselineProfile {
    // Both flavors have the same code on the way to the first dashboard, so they share one profile.
    mergeIntoMain = true
    warnings.disabledVariants = false
}

android {
    configureAndroid()
    defaultConfig.targetSdk = TARGET_SDK
    // R8 and resource shrinking. There is no signing configuration, because scripts/sign-release.sh signs the APKs and
    // no code of a Gradle plugin thus runs next to the signing key.
    buildTypes.named("release") { optimization.enable = true }
    // AGP encrypts this list of the dependencies for Google Play, so nobody else can read what is in the APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

val checkFlavorsSideBySide = tasks.register<FlavorsSideBySide>("checkFlavorsSideBySide")
tasks.named("check") { dependsOn(checkFlavorsSideBySide) }

androidComponents {
    finalizeDsl { android ->
        android.defaultConfig.versionCode = versionCodeOf(android.defaultConfig.versionName.orEmpty())
    }
    // The plugin adds this build type for benchmarks, and the project has none.
    beforeVariants(selector().withBuildType("benchmarkRelease")) { it.enable = false }
    onVariants { variant ->
        val shortcuts =
            tasks.register<StaticShortcuts>("write${variant.name.replaceFirstChar(Char::uppercase)}Shortcuts") {
                template = layout.projectDirectory.file("src/main/app_shortcuts.xml")
                applicationId = variant.applicationId
            }
        variant.sources.res?.addGeneratedSourceDirectory(shortcuts, StaticShortcuts::resources)
    }
    onVariants(selector().withBuildType("release")) { variant ->
        checkFlavorsSideBySide.configure { manifests.add(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)) }
    }
    onVariants(selector().withFlavor("distribution" to "foss")) { variant ->
        val check =
            tasks.register<GoogleFreeTask>("check${variant.name.replaceFirstChar(Char::uppercase)}IsGoogleFree") {
                libraries = librariesOf(variant.runtimeConfiguration)
            }
        tasks.named("check") { dependsOn(check) }
    }
}
