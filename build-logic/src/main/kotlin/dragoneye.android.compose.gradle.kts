import org.dr460nf1r3.dragoneye.buildlogic.library
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    compilerOptions.optIn.addAll(
        "androidx.compose.material3.ExperimentalMaterial3Api",
        "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
    )
}

roborazzi {
    outputDir = layout.projectDirectory.dir("src/test/screenshots")
}

dependencies {
    val bom = platform(library("androidx-compose-bom"))
    add("implementation", bom)
    add("lintChecks", library("compose-lints"))
}
