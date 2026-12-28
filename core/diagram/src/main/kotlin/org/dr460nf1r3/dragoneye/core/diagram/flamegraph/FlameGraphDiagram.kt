package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import android.content.res.Resources
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.noData

private const val NAMED_FUNCTIONS = 5

internal fun flameGraphDiagram(
    request: DiagramRequest,
    content: FlameGraphContent,
): Diagram {
    val words = request.words
    val shown = request.frames.firstOrNull()
    return when (val result = shown?.run { profileOf(frame) }) {
        null -> {
            noData(words)
        }

        is ProfileResult.MissingField -> {
            val frame = shown.frame.run { name ?: refId }
            Diagram.Message(words.getString(R.string.diagram_missing_field, frame, result.name))
        }

        is ProfileResult.NoNumbers -> {
            Diagram.Message(words.getString(R.string.diagram_no_numbers, result.name))
        }

        is ProfileResult.Read -> {
            val profile = result.profile
            val field = shown.fields.first { it.field.name == COST_FIELD }
            val texts = CostTexts(profile = profile, field = field, words = words, locale = request.locale)
            val scene =
                FlameScene(
                    profile = profile,
                    functions = profile.functions(),
                    texts = texts,
                    isGraphOnly = content.isGraphOnly,
                )
            if (profile.total == 0.0) noData(words) else Diagram.Flames(scene, scene.description(words))
        }
    }
}

private fun FlameScene.description(words: Resources): String {
    val before = texts.valueOf(profile.totalOf(profile.baseline))
    val later = profile.comparison?.let(profile::totalOf)
    val highest =
        functions
            .sortedByDescending { it.own }
            .take(NAMED_FUNCTIONS)
            .joinToString { words.getString(R.string.diagram_name_value, it.name, texts.valueOf(it.own)) }
    val total = if (later == null) before else words.getString(R.string.diagram_totals, before, texts.valueOf(later))
    return words.getString(R.string.diagram_profile, total, highest)
}
