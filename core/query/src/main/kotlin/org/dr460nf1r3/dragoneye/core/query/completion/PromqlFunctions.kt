package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind

/**
 * The aggregations and functions with their documentation. Each line of `functions.tsv` has the name, the signature and
 * the description.
 *
 * Ported from `packages/grafana-prometheus/src/promql.ts` of the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal object PromqlFunctions {
    val all: List<Completion> by lazy {
        val file = Completion::class.java.getResource("/org/dr460nf1r3/dragoneye/core/query/functions.tsv")
        val table = checkNotNull(file) { "There are no functions" }
        table.readText().trim().lines().map { line ->
            val (name, signature, description) = line.split("\t")
            Completion(
                kind = Kind.FUNCTION,
                label = name,
                insertion = name,
                detail = signature,
                documentation = description.replace(oldValue = "\\n", newValue = "\n"),
            )
        }
    }
}
