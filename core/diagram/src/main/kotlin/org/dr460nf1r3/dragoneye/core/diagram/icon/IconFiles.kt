package org.dr460nf1r3.dragoneye.core.diagram.icon

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import kotlin.time.Duration.Companion.seconds

private val PATIENCE = 5.seconds
private val ONE_COLOR_ICONS =
    setOf("grafana", "favorite", "heart-break", "heart", "panel-add", "library-panel", "circle-mono")

/** The icons that exist, by the [paths] of their files. A drawing does not wait long for them. */
internal suspend fun PanelFiles.icons(paths: Set<String>): Map<String, SvgIcon> =
    coroutineScope { paths.map { path -> async { icon(path)?.let { path to it } } }.awaitAll() }
        .filterNotNull()
        .toMap()

private suspend fun PanelFiles.icon(path: String): SvgIcon? =
    (withTimeoutOrNull(PATIENCE) { text(path) } as? Outcome.Success)?.let { svgIconOf(it.value) }

/** Grafana has the icons of its design system in several folders. */
internal fun iconPath(name: String): String {
    val folder =
        when {
            name.startsWith("gf-") -> "custom"
            name in ONE_COLOR_ICONS -> "mono"
            else -> "unicons"
        }
    return "img/icons/$folder/$name.svg"
}
