package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.NATURAL_ORDER
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val BY_PLACE = "manual"
private const val BY_NAME = "name"

internal val ORDER_FIELDS: StepReader =
    stepWith<OrderOptions> { frames, _ -> orderedFields(frames, sourceNamesOf(frames)) }

/**
 * Fields have a place, or an order by their names and labels.
 * Ported from packages/grafana-data/src/transformations/transformers/order.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
internal data class OrderOptions(
    val indexByName: Map<String, JsonElement> = emptyMap(),
    val orderByMode: String = BY_PLACE,
    val orderBy: List<By> = emptyList(),
) {
    @Serializable
    data class By(
        val type: String = "",
        val name: String = "",
        @SerialName("desc") val isDescending: Boolean = false,
    )
}

internal fun OrderOptions.orderedFields(
    frames: List<Frame>,
    nameOf: FieldNaming,
): List<Frame> =
    frames.map { frame ->
        val fields = frame.fields.map { it to nameOf(it, frame) }
        frame.copy(fields = if (orderByMode == BY_PLACE) byPlace(fields) else byValue(fields))
    }

private fun OrderOptions.byPlace(fields: List<Pair<Field, String>>): List<Field> =
    fields.sortedBy { (_, name) -> placeOf(name) }.map { (field) -> field }

private fun OrderOptions.placeOf(name: String): Double =
    (indexByName[name] as? JsonPrimitive)?.doubleOrNull?.takeIf { it % 1 == 0.0 } ?: Double.MAX_VALUE

private fun OrderOptions.byValue(fields: List<Pair<Field, String>>): List<Field> {
    val time = fields.find { (field) -> field.column is Column.Times }
    val others = fields.filter { it !== time }.sortedWith(comparator())
    return (listOfNotNull(time) + others).map { (field) -> field }
}

private fun OrderOptions.comparator(): Comparator<Pair<Field, String>> =
    orderBy.map { it.comparator() }.fold(Comparator { _, _ -> 0 }) { first, next -> first.then(next) }

private fun OrderOptions.By.comparator(): Comparator<Pair<Field, String>> {
    val order = compareBy<Pair<Field, String>, String>(NATURAL_ORDER) { valueOf(it) }
    return if (isDescending) order.reversed() else order
}

private fun OrderOptions.By.valueOf(named: Pair<Field, String>): String {
    val (field, shown) = named
    return if (type == BY_NAME) shown else field.labels[name].orEmpty()
}
