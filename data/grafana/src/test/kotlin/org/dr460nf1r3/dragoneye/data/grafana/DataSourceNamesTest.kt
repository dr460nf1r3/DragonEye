package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.junit.Assert.assertEquals
import org.junit.Test

class DataSourceNamesTest {
    @Test
    fun `finds the data source of each form of a reference`() {
        val expected =
            mapOf(
                "null" to null,
                "{}" to null,
                "\"Logs\"" to "loki",
                "\"loki\"" to "loki",
                "\"default\"" to "prometheus",
                """{"uid": "loki"}""" to "loki",
                $$"""{"uid": "$source"}""" to "\$source",
                """{"type": "loki"}""" to "loki",
                """{"type": "prometheus", "uid": null}""" to "prometheus",
                """{"type": "tempo"}""" to null,
            )

        assertEquals(expected, expected.mapValues { (text, _) -> Fixtures.names.uidOf(Json.parseToJsonElement(text)) })
    }

    @Test
    fun `finds the type of a variable in each form`() {
        val source =
            Variable.DataSource(
                name = "source",
                label = null,
                isHidden = false,
                saved = null,
                sourceType = "loki",
                regex = null,
                choice = Variable.Choice(isMulti = false, hasAll = false, allValue = null),
            )
        val names = Fixtures.names.with(listOf(source))
        val expected =
            mapOf(
                "\$source" to "loki",
                "\${source}" to "loki",
                "[[source]]" to "loki",
                "\$sourceé" to "loki",
                "\$é" to null,
            )

        assertEquals(expected, expected.mapValues { (uid, _) -> names.typeOf(uid) })
    }

    @Test
    fun `has no default without a list of data sources`() {
        assertEquals("", DataSourceNames(emptyList()).default)
    }
}
