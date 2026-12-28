package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.OPTIONS
import org.dr460nf1r3.dragoneye.core.transform.Step
import org.dr460nf1r3.dragoneye.core.transform.StepReader

/**
 * Removes, moves and renames fields in one step.
 * Ported from packages/grafana-data/src/transformations/transformers/organize.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class OrganizeOptions(
    val excludeByName: Map<String, JsonElement> = emptyMap(),
    val includeByName: Map<String, JsonElement> = emptyMap(),
)

internal val ORGANIZE_FIELDS: StepReader =
    StepReader { options ->
        val selection = OPTIONS.decodeFromJsonElement<OrganizeOptions>(options)
        val order = OPTIONS.decodeFromJsonElement<OrderOptions>(options)
        val names = OPTIONS.decodeFromJsonElement<RenameOptions>(options)
        Step { frames, _ ->
            val selected = selection.selected(frames)
            val isSingle = selected.size == 1
            val nameOf = sourceNamesOf(if (isSingle == (frames.size == 1)) frames else selected)
            names.renamedFields(order.orderedFields(selected, nameOf), if (isSingle) nameOf else NAMES_IN_FRAME)
        }
    }

private fun OrganizeOptions.selected(frames: List<Frame>) =
    frames.withFields(include = includeByName.chosen(), exclude = excludeByName.chosen())

private fun Map<String, JsonElement>.chosen(): Matcher? =
    filterValues { (it as? JsonPrimitive)?.booleanOrNull == true }.keys.ifEmpty { null }?.let(Matcher::ByNames)
