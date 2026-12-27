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
                    "*_Factory",
                    "*_Factory$*",
                    "*_GeneratedInjector",
                    "*_HiltComponents*",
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
        verify {
            rule("Line coverage of each module") {
                minBound(70)
            }
        }
    }
}
