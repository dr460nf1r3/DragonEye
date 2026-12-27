package org.dr460nf1r3.dragoneye.core.query.promql

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Compares the trees with those of the original parser, for complete queries and for queries with errors.
 *
 * Each line of `trees.txt` is a query as a JSON string, a tab and the tree. To record the file again, parse the same
 * queries with `parser.parse(query)` of the npm package `@prometheus-io/lezer-promql` and write each node as
 * `name:from-to(children)`.
 */
class PromqlTreeTest {
    @Test
    fun `gives the tree of the original parser`() {
        val lines = checkNotNull(javaClass.getResource("/trees.txt")).readText().trim().lines()

        val actual =
            lines.map { line ->
                val query = line.substringBefore("\t")
                "$query\t${dump(PromqlGrammar.parse(Json.decodeFromString<String>(query)))}"
            }

        assertEquals(lines.joinToString("\n"), actual.joinToString("\n"))
    }

    private fun dump(node: SyntaxNode): String {
        val children = node.children.joinToString(" ", transform = ::dump)
        return "${node.name}:${node.start}-${node.end}" + if (children.isEmpty()) "" else "($children)"
    }
}
