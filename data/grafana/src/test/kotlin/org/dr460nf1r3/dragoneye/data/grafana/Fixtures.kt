package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Reads an answer that the Grafana of the test stack gave. */
internal fun recorded(name: String): String =
    checkNotNull(Fixtures::class.java.getResource("/$name.json")) { "There is no recorded answer $name" }.readText()

internal fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

internal fun recordedPanel(id: Int): JsonObject {
    val top = json(recorded("dashboard-panels")).group("dashboard").groups("panels")
    return (top + top.flatMap { it.groups("panels") }).single { it.text("id") == "$id" }
}

internal fun answer(
    body: String,
    status: Int = 200,
): Outcome<ApiResponse> = Outcome.Success(ApiResponse(status, body))

internal fun <T> Outcome<T>.value(): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> throw AssertionError("The call failed: $error")
    }

/** Fails with the value if it is null or has another type. */
internal inline fun <reified T : Any> Any?.cast(): T = checkNotNull(this as? T) { "Expected ${T::class} but got $this" }

internal fun source(
    uid: String,
    name: String,
    type: String,
    isDefault: Boolean = false,
): DataSource = DataSource(uid = uid, name = name, type = type, isDefault = isDefault)

internal object Fixtures {
    val names =
        DataSourceNames(
            listOf(
                source(uid = "alertmanager", name = "Alertmanager", type = "alertmanager"),
                source(uid = "prometheus", name = "Prometheus", type = "prometheus", isDefault = true),
                source(uid = "loki", name = "Logs", type = "loki"),
            ),
        )
}

/** A Prometheus query of which only the answer is of interest. */
internal fun target(
    refId: String,
    format: String = "time_series",
    legend: String? = null,
) = Target(
    refId = refId,
    sourceUid = "prometheus",
    expression = "",
    legend = legend,
    isInstant = false,
    isRange = true,
    format = format,
    minStep = null,
    model = JsonObject(emptyMap()),
)

/** The content of a panel that only has a type and options. */
internal fun contentOf(
    type: String,
    options: String,
): PanelContent = PanelContentParser.parse(json("""{"type": "$type", "options": $options}"""))
