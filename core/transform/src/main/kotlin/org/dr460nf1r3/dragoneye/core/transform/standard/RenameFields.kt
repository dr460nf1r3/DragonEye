package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith

internal val RENAME_FIELDS: StepReader =
    stepWith<RenameOptions> { frames, _ -> renamedFields(frames, NAMES_IN_FRAME) }

/**
 * Another name is a display name, so later steps still know the first one.
 * Ported from packages/grafana-data/src/transformations/transformers/rename.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
internal data class RenameOptions(
    val renameByName: Map<String, JsonElement> = emptyMap(),
)

internal fun RenameOptions.renamedFields(
    frames: List<Frame>,
    nameOf: FieldNaming,
): List<Frame> =
    if (renameByName.isEmpty()) {
        frames
    } else {
        frames.map { frame ->
            frame.copy(fields = frame.fields.map { it.renamed(newNameOf(nameOf(it, frame))) })
        }
    }

private fun RenameOptions.newNameOf(name: String): String? =
    (renameByName[name] as? JsonPrimitive)?.takeIf { it.isString }?.run { content.ifEmpty { null } }

internal fun Field.renamed(displayName: String?): Field =
    if (displayName == null) this else copy(options = options.copy(displayName = displayName))
