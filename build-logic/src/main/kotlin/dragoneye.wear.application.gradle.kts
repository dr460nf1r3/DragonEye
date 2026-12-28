import com.android.build.api.artifact.SingleArtifact
import org.dr460nf1r3.dragoneye.buildlogic.PHONE_MANIFEST
import org.dr460nf1r3.dragoneye.buildlogic.WatchMatchesPhone
import org.dr460nf1r3.dragoneye.buildlogic.phoneApp

// The app of the watch. It has no flavor, because a watch without Google Play services has no Data Layer.
plugins {
    id("dragoneye.application.base")
    id("dragoneye.wear.compose")
}

android {
    defaultConfig {
        val phone = phoneApp()
        applicationId = phone.applicationId
        versionName = phone.versionName
    }
}

val phone = configurations.dependencyScope("phone")
val phoneManifest = configurations.resolvable(PHONE_MANIFEST) { extendsFrom(phone.get()) }
dependencies.add(phone.name, dependencies.project(":app", PHONE_MANIFEST))

val checkWatchMatchesPhone =
    tasks.register<WatchMatchesPhone>("checkWatchMatchesPhone") { this.phone.from(phoneManifest) }
tasks.named("check") { dependsOn(checkWatchMatchesPhone) }

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        checkWatchMatchesPhone.configure { watch = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST) }
    }
}
