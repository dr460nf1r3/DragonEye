plugins {
    base
    id("com.autonomousapps.dependency-analysis")
    id("dragoneye.detekt")
}

detekt.source.setFrom("build.gradle.kts", "settings.gradle.kts", "build-logic/src", "build-logic/build.gradle.kts")

dependencyAnalysis {
    issues {
        all {
            onAny { severity("fail") }
        }
    }
    // These libraries are split into artifacts that the project uses through one of them.
    structure {
        bundle("activity") {
            primary("androidx.activity:activity-compose")
            includeGroup("androidx.activity")
        }
        bundle("compose-foundation") {
            primary("androidx.compose.foundation:foundation")
            includeGroup("androidx.compose.foundation")
        }
        bundle("compose-ui") {
            primary("androidx.compose.ui:ui")
            includeGroup("androidx.compose.ui")
        }
        // The code that Hilt generates uses the libraries that are not from its group.
        bundle("hilt") {
            primary("com.google.dagger:hilt-android")
            includeGroup("com.google.dagger")
            includeDependency("javax.inject:javax.inject")
            includeDependency("androidx.annotation:annotation")
            includeDependency("androidx.fragment:fragment")
            includeDependency("androidx.lifecycle:lifecycle-viewmodel")
            includeDependency("androidx.lifecycle:lifecycle-viewmodel-savedstate")
        }
        bundle("robolectric") {
            primary("org.robolectric:robolectric")
            includeGroup("org.robolectric")
        }
    }
}

val ktlintCheck =
    tasks.register<Exec>("ktlintCheck") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Checks the format with the ktlint of the development shell, which is also the one of nix fmt."
        commandLine("ktlint", "**/*.kt", "**/*.kts", "!**/build/**")
    }

tasks.named("check") {
    dependsOn(ktlintCheck, "buildHealth", gradle.includedBuild("build-logic").task(":check"))
}
