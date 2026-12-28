package org.dr460nf1r3.dragoneye.core.variableview

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator

/** A filter that the user edits. The missing part decides what the sheet asks next. */
@Serializable
internal data class FilterDraft(
    val label: String? = null,
    val operator: Operator? = null,
    val values: List<String> = emptyList(),
) {
    enum class Step { LABEL, OPERATOR, VALUES }
}

internal val FilterDraft.step: FilterDraft.Step
    get() =
        when {
            label == null -> FilterDraft.Step.LABEL
            operator == null -> FilterDraft.Step.OPERATOR
            else -> FilterDraft.Step.VALUES
        }

/** The values belong to the label, so another one needs new values. */
internal fun FilterDraft.withLabel(new: String): FilterDraft =
    if (new == label) this else FilterDraft(label = new, operator = operator)

internal fun FilterDraft.toFilter(values: List<String>): LabelFilter? =
    if (label == null || operator == null || values.isEmpty()) null else LabelFilter(label, operator, values)

internal fun LabelFilter.toDraft() = FilterDraft(label = label, operator = operator, values = values)
