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

// Roborazzi copies the images to the build directory, and back after each run, also from the build cache. An image that
// was deleted or moved to another module would come back.
tasks.withType<Test>().configureEach {
    val references = layout.projectDirectory.dir("src/test/screenshots").asFile
    val copies = layout.buildDirectory.dir("intermediates/roborazzi")
    doFirst {
        val all =
            copies
                .get()
                .asFile
                .listFiles()
                .orEmpty()
        all.filterNot { references.resolve(it.name).exists() }.forEach { it.delete() }
    }
}

dependencies {
    val bom = platform(library("androidx-compose-bom"))
    add("implementation", bom)
    // The compiler must find the opt-in markers, also in a module that has no component yet.
    listOf("compileOnly", "testCompileOnly").forEach { add(it, library("androidx-compose-material3")) }
    add("lintChecks", library("compose-lints"))
}
