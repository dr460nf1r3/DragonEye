package org.dr460nf1r3.dragoneye.buildlogic

import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.provider.Provider

/** The libraries that end in the app, with those that another library brings. */
internal fun librariesOf(configuration: Configuration): Provider<Set<String>> =
    configuration.incoming.resolutionResult.rootComponent.map { root ->
        val components = mutableSetOf(root)
        val open = ArrayDeque(components)
        while (open.isNotEmpty()) open += open.removeFirst().dependencies().filter(components::add)
        components.map { it.id }.filterIsInstance<ModuleComponentIdentifier>().mapTo(mutableSetOf()) { "$it" }
    }

private fun ResolvedComponentResult.dependencies(): List<ResolvedComponentResult> =
    dependencies.filterIsInstance<ResolvedDependencyResult>().map { it.selected }
