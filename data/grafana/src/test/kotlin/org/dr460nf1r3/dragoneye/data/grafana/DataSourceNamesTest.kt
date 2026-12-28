package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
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
    fun `has no default without a list of data sources`() {
        assertEquals("", DataSourceNames(emptyList()).default)
    }
}
