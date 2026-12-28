package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

internal fun Project.library(alias: String): Provider<MinimalExternalModuleDependency> =
    extensions
        .getByType<VersionCatalogsExtension>()
        .named("libs")
        .findLibrary(alias)
        .orElseThrow { IllegalArgumentException("gradle/libs.versions.toml has no library named $alias") }
