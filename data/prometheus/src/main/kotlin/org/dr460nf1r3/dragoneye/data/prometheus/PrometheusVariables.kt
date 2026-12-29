package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.query.filter.PromqlFilters
import javax.inject.Inject

/** Asks each Prometheus through the data source proxy of Grafana. */
public class PrometheusVariables
    @Inject
    constructor(
        http: AuthenticatedHttp,
        threads: ParserThreads,
    ) : SourceVariables {
        private val names = ProxyLabelQueries(http, threads)
        override val hasGroups: Boolean = true
        override val operators: List<LabelFilter.Operator> = PromqlFilters.operators

        override suspend fun options(
            profile: Profile,
            query: SourceVariables.Query,
        ): Outcome<List<VariableOption>> =
            MetricFindQuery(names, profile, query).run().then { texts ->
                Outcome.Success(texts.map { VariableOption(text = it, value = it) })
            }

        override suspend fun labels(
            profile: Profile,
            scope: SourceVariables.Scope,
        ): Outcome<List<String>> =
            namesFor(scope) { matches ->
                names.names(profile = profile, source = scope.source, matches = matches, range = scope.range)
            }

        override suspend fun values(
            profile: Profile,
            label: String,
            scope: SourceVariables.Scope,
        ): Outcome<List<String>> =
            namesFor(scope) { matches ->
                names.values(
                    profile = profile,
                    source = scope.source,
                    label = label,
                    matches = matches,
                    range = scope.range,
                )
            }

        override fun filtered(
            expression: String,
            filters: List<LabelFilter>,
        ): String? = PromqlFilters.filtered(expression, filters)

        override fun canHave(filter: LabelFilter): Boolean = filter.operator in operators

        override fun textOf(filters: List<LabelFilter>): String = PromqlFilters.textOf(filters)

        // The selectors are in the address, which a reverse proxy limits, so many of them need several requests.
        private suspend fun namesFor(
            scope: SourceVariables.Scope,
            find: suspend (List<String>) -> Outcome<List<String>>,
        ): Outcome<List<String>> {
            val selectors = scope.expressions.flatMap(PromqlFilters::selectorsIn)
            val readable = selectors.mapNotNull { PromqlFilters.filtered(it, scope.filters) }
            val all = listOfNotNull(PromqlFilters.filtered(ALL_SERIES, scope.filters))
            val filtered = readable.ifEmpty { all }.distinct() - ALL_SERIES
            val found = sortedSetOf<String>()
            filtered.chunked(SELECTORS_AT_ONCE).ifEmpty { listOf(emptyList()) }.forEach { matches ->
                when (val outcome = find(matches)) {
                    is Outcome.Success -> found += outcome.value
                    is Outcome.Failure -> return outcome
                }
            }
            return Outcome.Success(found.toList())
        }

        private companion object {
            const val ALL_SERIES = "{}"
            const val SELECTORS_AT_ONCE = 20
        }
    }
