package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/**
 * Adds what each module with composables needs, with the [material] library of the phone or of the watch. The compiler
 * must find the opt-in markers of this library, also in a module that has no component yet.
 */
internal fun Project.configureCompose(
    material: String,
    optIns: List<String>,
) {
    tasks.withType<KotlinCompilationTask<*>>().configureEach { compilerOptions.optIn.addAll(optIns) }
    dependencies {
        add("implementation", platform(library("androidx-compose-bom")))
        listOf("compileOnly", "testCompileOnly").forEach { add(it, library(material)) }
        add("lintChecks", library("compose-lints"))
    }
}
