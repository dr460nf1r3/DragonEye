package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.data.grafana.SharedChoice.Names
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The upstream tests also cover the editor, which the app does not have.
 * Ported from `public/app/features/dashboard-scene/utils/crossDashboardVariablesSelection.test.ts` of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class SharedChoiceTest {
    private val environment =
        SharedVariables(global = listOf(custom("region"), custom("env")), folder = listOf(custom("cluster")))
    private val all = """{"global": "all", "folder": "all"}"""

    @Test
    fun `reads all, none and names, and a missing scope has none`() {
        val everything = Names(isAll = true)
        assertEquals(
            SharedChoice(
                global = everything,
                folder = Names(),
            ),
            sharedChoice("""{"global": "all", "folder": "none"}"""),
        )
        assertEquals(
            SharedChoice(
                global = everything,
                folder = Names(),
            ),
            sharedChoice("""{"global": "all"}"""),
        )
        assertEquals(
            SharedChoice(
                global = Names(),
                folder = everything,
            ),
            sharedChoice("""{"global": [], "folder": "all"}"""),
        )
        val listed =
            SharedChoice(
                global = Names(listed = setOf("env", "ds")),
                folder = Names(listed = setOf("cluster")),
            )
        assertEquals(listed, sharedChoice("""{"global": ["env", "ds"], "folder": ["cluster"]}"""))
    }

    @Test
    fun `an annotation that is not valid chooses nothing`() {
        val invalid =
            listOf(null, "", "{not-json", """["env"]""", """{"global": 123}""", """{"global": "all", "folder": [1]}""")

        assertEquals(emptyList<SharedChoice>(), invalid.mapNotNull(::sharedChoice))
        assertNull(sharedChoice("""{"global": "none", "folder": []}"""))
    }

    @Test
    fun `gives the chosen variables, the global ones first and each scope by name`() {
        assertEquals(listOf("env", "region", "cluster"), environment.names(all))
        assertEquals(listOf("env", "region"), environment.names("""{"global": "all"}"""))
        assertEquals(listOf("env", "cluster"), environment.names("""{"global": ["env"], "folder": ["cluster"]}"""))
    }

    @Test
    fun `a variable of the folder or of the dashboard hides a global one`() {
        val shadowed =
            SharedVariables(
                global =
                    listOf(
                        custom(
                            name = "env",
                            query = "global",
                        ),
                    ),
                folder =
                    listOf(
                        custom(
                            name = "env",
                            query = "folder",
                        ),
                    ),
            )

        assertEquals(
            listOf(
                custom(
                    name = "env",
                    query = "folder",
                ),
            ),
            shadowed.picked("""{"global": ["env"], "folder": "none"}"""),
        )
        assertEquals(emptyList<String>(), shadowed.names("""{"global": "all", "folder": "none"}"""))
        assertEquals(listOf("region", "cluster"), environment.names(all, own = setOf("env")))
    }

    @Test
    fun `adds the variable that gives the data source`() {
        listOf("\${ds}", "\$ds", "[[ds]]", "\${ds:raw}").forEach { reference ->
            val shared =
                SharedVariables(
                    global =
                        listOf(
                            source(
                                name = "ds",
                                source = "",
                            ),
                            query(
                                name = "labels",
                                source = reference,
                            ),
                        ),
                )
            assertEquals(reference, listOf("ds", "labels"), shared.names("""{"global": ["labels"]}"""))
        }
        val chain =
            SharedVariables(
                listOf(
                    source(
                        name = "a",
                        source = "",
                    ),
                    source(
                        name = "b",
                        source = "\$a",
                    ),
                ),
                folder =
                    listOf(
                        query(
                            name = "labels",
                            source = "\$b",
                        ),
                    ),
            )
        assertEquals(listOf("a", "b", "labels"), chain.names("""{"folder": ["labels"]}"""))
        assertEquals(listOf("labels"), chain.names("""{"folder": ["labels"]}""", own = setOf("b")))
    }

    @Test
    fun `ignores a data source that is not a shared variable`() {
        val variables =
            listOf(
                source(
                    name = "ds",
                    source = "",
                ),
                query(
                    name = "uid",
                    source = "prom",
                ),
                query(
                    name = "missing",
                    source = "\$no",
                ),
                query(
                    name = "loop",
                    source = "\$loop",
                ),
            )

        val names = SharedVariables(variables).names("""{"global": ["uid", "missing", "loop"]}""")

        assertEquals(listOf("loop", "missing", "uid"), names)
    }

    private fun SharedVariables.picked(
        annotation: String,
        own: Set<String> = emptySet(),
    ) = checkNotNull(sharedChoice(annotation)).pick(this, own)

    private fun SharedVariables.names(
        annotation: String,
        own: Set<String> = emptySet(),
    ) = picked(annotation, own).map { it.group("spec").text("name") }

    private fun custom(
        name: String,
        query: String = "a,b",
    ): JsonObject = json("""{"kind": "CustomVariable", "spec": {"name": "$name", "query": "$query"}}""")

    private fun query(
        name: String,
        source: String,
    ): JsonObject {
        val query = """{"kind": "DataQuery", "datasource": {"name": "$source"}, "spec": {}}"""
        return json("""{"kind": "QueryVariable", "spec": {"name": "$name", "query": $query}}""")
    }

    private fun source(
        name: String,
        source: String,
    ): JsonObject = json("""{"kind": "AdhocVariable", "datasource": {"name": "$source"}, "spec": {"name": "$name"}}""")
}
