import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    id("com.autonomousapps.dependency-analysis")
    id("dragoneye.detekt")
    id("org.jetbrains.kotlinx.kover")
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.allWarningsAsErrors = true
}

if (path.startsWith(":core:") || path.startsWith(":data:")) {
    configure<KotlinBaseExtension> { explicitApi() }
    // detekt reads the mode from the Kotlin extension in JVM modules only, and then reports each `public`.
    // The mode is not for tests, as in the compiler.
    tasks.withType<Detekt>().named { "Test" !in it }.configureEach { freeCompilerArgs.add("-Xexplicit-api=strict") }
}

// The task without type resolution would analyse the same files with fewer rules.
detekt.source.setFrom()
tasks.detekt {
    dependsOn("detektMain", "detektTest")
}

kover {
    reports {
        filters {
            excludes {
                // Hilt and the Compose compiler generate these, so no test of ours can reach their branches.
                classes(
                    "*_*Factory",
                    "*_*Factory$*",
                    "*_GeneratedInjector",
                    "*_HiltComponents*",
                    "*_HiltModules*",
                    "*_MembersInjector",
                    "*.ComposableSingletons$*",
                    "*.Dagger*",
                    "*.Hilt_*",
                    "dagger.hilt.internal.aggregatedroot.codegen.*",
                    "hilt_aggregated_deps.*",
                )
                // Previews run in the IDE only.
                annotatedBy("androidx.compose.ui.tooling.preview.Preview*")
            }
        }
    }
}

// The code of a testing module is test code, like the code in src/test of the other modules.
if (!path.startsWith(":testing:")) {
    kover.reports.verify.rule("Line coverage of each module") {
        minBound(70)
    }
}
