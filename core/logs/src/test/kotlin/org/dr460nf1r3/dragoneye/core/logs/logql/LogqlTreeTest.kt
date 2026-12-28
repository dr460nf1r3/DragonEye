package org.dr460nf1r3.dragoneye.core.logs.logql

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode
import org.junit.Assert.assertEquals
import org.junit.Test

/** Compares the trees with those of the original parser. */
class LogqlTreeTest {
    /** Ported from `test/expression.txt` of `@grafana/lezer-logql` 0.4.2 (Apache-2.0). */
    @Test
    fun `gives the trees of the upstream tests`() {
        val cases = CASE.findAll(linesOf("expression.txt").joinToString("\n")).map { it.destructured }.toList()

        val expected = cases.map { (name, _, tree) -> name to tree.filterNot(Char::isWhitespace) }
        assertEquals(83, cases.size)
        assertEquals(expected, cases.map { (name, query, _) -> name to LogqlGrammar.parse(query.trim()).toString() })
    }

    /**
     * Each line of `trees.txt` is a query as a JSON string, a tab and the nodes with their depth and their place. The
     * parser of the npm package `@grafana/lezer-logql` 0.4.2 wrote the nodes. The first 30 queries are our own, many
     * of them with errors.
     *
     * The other queries are ported from `pkg/logql/syntax/parser_test.go` of Loki 3.7.11 (AGPL-3.0-only).
     */
    @Test
    fun `gives the trees that the original parser made`() {
        val different =
            linesOf("trees.txt").filterNot { line ->
                val (query, tree) = line.split("\t")
                tree == nodesIn(LogqlGrammar.parse(Json.decodeFromString<String>(query)), depth = 0).joinToString(" ")
            }

        assertEquals(emptyList<String>(), different)
    }

    private fun nodesIn(
        node: SyntaxNode,
        depth: Int,
    ): List<String> =
        listOf("$depth${node.name}:${node.start}-${node.end}") + node.children.flatMap { nodesIn(it, depth + 1) }

    private fun linesOf(file: String) = checkNotNull(javaClass.getResource("/$file")).readText().trim().lines()

    private companion object {
        val CASE = Regex("""#\s*(.*)\n([\s\S]*?)==+>([\s\S]*?)(?=\n+#|$)""")
    }
}
