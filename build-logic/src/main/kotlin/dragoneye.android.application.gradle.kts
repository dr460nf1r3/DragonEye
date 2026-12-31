import com.android.build.api.artifact.SingleArtifact
import dev.detekt.gradle.Detekt
import org.dr460nf1r3.dragoneye.buildlogic.ChangelogResource
import org.dr460nf1r3.dragoneye.buildlogic.FlavorsSideBySide
import org.dr460nf1r3.dragoneye.buildlogic.GoogleFreeTask
import org.dr460nf1r3.dragoneye.buildlogic.PHONE_MANIFEST
import org.dr460nf1r3.dragoneye.buildlogic.StaticShortcuts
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

val checkFlavorsSideBySide = tasks.register<FlavorsSideBySide>("checkFlavorsSideBySide")
tasks.named("check") { dependsOn(checkFlavorsSideBySide) }

val phoneManifest = configurations.consumable(PHONE_MANIFEST)

androidComponents {
    // The plugin adds this build type for benchmarks, and the project has none.
    beforeVariants(selector().withBuildType("benchmarkRelease")) { it.enable = false }
    // The plugin copies this build type from release and turns off only isMinifyEnabled, which optimization.enable
    // overrides. The recording would have the names that R8 gives, and they are different in the next build.
    finalizeDsl { it.buildTypes.named("nonMinifiedRelease") { optimization.enable = false } }
    onVariants { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val shortcuts =
            tasks.register<StaticShortcuts>("write${name}Shortcuts") {
                template = layout.projectDirectory.file("src/main/app_shortcuts.xml")
                applicationId = variant.applicationId
            }
        variant.sources.res?.addGeneratedSourceDirectory(shortcuts, StaticShortcuts::resources)
        val changelog =
            tasks.register<ChangelogResource>("write${name}Changelog") {
                script = rootProject.layout.projectDirectory.file("scripts/changelog-section.sh")
                changelog.from(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
                version = variant.outputs.single().versionName
            }
        variant.sources.res?.addGeneratedSourceDirectory(changelog, ChangelogResource::resources)
    }
    onVariants(selector().withBuildType("release")) { variant ->
        checkFlavorsSideBySide.configure { manifests.add(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)) }
    }
    onVariants(selector().withName("fullRelease")) { variant ->
        phoneManifest.configure { outgoing.artifact(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)) }
    }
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
