package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Adds the [runtime] library of Hilt and its compiler, which the JVM and the Android modules share. */
internal fun Project.addHilt(runtime: String) {
    dependencies {
        add("implementation", library(runtime))
        add("ksp", library("hilt-compiler"))
        constraints {
            add("ksp", library("kotlin-metadata")) {
                because("Hilt 2.61 brings kotlin-metadata-jvm 2.3.21, which cannot read the metadata of Kotlin 2.5.0")
            }
        }
    }
}
