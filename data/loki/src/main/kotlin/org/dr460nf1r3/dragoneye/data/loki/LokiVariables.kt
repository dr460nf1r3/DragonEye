package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.dr460nf1r3.dragoneye.core.alerts.patternOfAny
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.pathSegment
import org.dr460nf1r3.dragoneye.core.dashboard.SourceVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.LogqlFilter
import org.dr460nf1r3.dragoneye.core.logs.logql.withFilters
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Asks each Loki through the data source proxy of Grafana. */
public class LokiVariables
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val threads: ParserThreads,
    ) : SourceVariables {
        private val logs = ProxyLogSource(http, threads)
        override val hasGroups: Boolean = false

        /** The Loki plugin does not have the operators for many values, so a link to Grafana could not use them. */
        override val operators: List<Operator> = Operator.entries.filterNot { it.hasManyValues }

        override suspend fun options(
            profile: Profile,
            query: SourceVariables.Query,
        ): Outcome<List<VariableOption>> =
            namesFor(profile, query).then { names ->
                Outcome.Success(names.map { VariableOption(text = it, value = it) })
            }

        /** The queries of the dashboard do not limit the labels, because Loki accepts only one selector. */
        override suspend fun labels(
            profile: Profile,
            scope: SourceVariables.Scope,
        ): Outcome<List<String>> =
            logs.labelNames(
                profile = profile,
                source = scope.source,
                range = scope.range,
                selector = selectorOf(scope.filters),
            )

        override suspend fun values(
            profile: Profile,
            label: String,
            scope: SourceVariables.Scope,
        ): Outcome<List<String>> =
            logs.labelValues(
                profile = profile,
                source = scope.source,
                label = label,
                range = scope.range,
                selector = selectorOf(scope.filters),
            )

        override fun filtered(
            expression: String,
            filters: List<LabelFilter>,
        ): String? = withFilters(expression, filters.map(::logqlOf))

        override fun canHave(filter: LabelFilter): Boolean = logqlOf(filter).isValid

        override fun textOf(filters: List<LabelFilter>): String = filters.joinToString(",") { "${logqlOf(it)}" }

        private suspend fun namesFor(
            profile: Profile,
            query: SourceVariables.Query,
        ): Outcome<List<String>> =
            when (val wanted = LokiVariableQuery.parse(query)) {
                null -> {
                    Outcome.Success(emptyList())
                }

                LokiVariableQuery.Names -> {
                    logs.labelNames(profile = profile, source = query.source, range = query.range)
                }

                is LokiVariableQuery.Values -> {
                    logs.labelValues(
                        profile = profile,
                        source = query.source,
                        label = wanted.label,
                        range = query.range,
                        selector = wanted.selector,
                    )
                }

                is LokiVariableQuery.FieldValues -> {
                    LokiApi(http = http, threads = threads, profile = profile, source = query.source).get(
                        endpoint = "detected_field/${pathSegment(wanted.field)}/values",
                        range = query.range,
                        parameters = listOf("query" to wanted.query, "limit" to "$MOST_LINES"),
                        read = LokiAnswerParser::fieldValues,
                    )
                }
            }

        private companion object {
            /** The number of lines in which Loki searches a field. Grafana uses the same one. */
            const val MOST_LINES = 1_000
        }
    }

// Loki refuses a selector that also accepts a stream without its labels. It has no meaning for the names then.
private fun selectorOf(filters: List<LabelFilter>): String? {
    val valid = filters.asSequence().map(::logqlOf).filter { it.isValid }
    val matchers = valid.mapNotNull { (it as? LogqlFilter.Text)?.matcher }.toList()
    return BuilderQuery(matchers).takeIf { it.isRunnable }?.toString()
}

private fun logqlOf(filter: LabelFilter): LogqlFilter {
    val value = filter.values.firstOrNull().orEmpty()
    return when (filter.operator) {
        Operator.EQUAL -> {
            textOf(label = filter.label, value = value, operation = Operation.EQUALS)
        }

        Operator.NOT_EQUAL -> {
            textOf(label = filter.label, value = value, operation = Operation.NOT_EQUALS)
        }

        Operator.MATCHES -> {
            textOf(label = filter.label, value = value, operation = Operation.MATCHES)
        }

        Operator.NOT_MATCHES -> {
            textOf(label = filter.label, value = value, operation = Operation.NOT_MATCHES)
        }

        Operator.ONE_OF -> {
            textOf(
                label = filter.label,
                value = patternOfAny(filter.values),
                operation = Operation.MATCHES,
            )
        }

        Operator.NONE_OF -> {
            textOf(
                label = filter.label,
                value = patternOfAny(filter.values),
                operation = Operation.NOT_MATCHES,
            )
        }

        Operator.LESS,
        Operator.LESS_OR_EQUAL,
        Operator.GREATER,
        Operator.GREATER_OR_EQUAL,
        -> {
            LogqlFilter.Amount(label = filter.label, sign = filter.operator.sign, value = value)
        }
    }
}

private fun textOf(
    label: String,
    value: String,
    operation: Operation,
) = LogqlFilter.Text(LabelMatcher(label, value, operation))
