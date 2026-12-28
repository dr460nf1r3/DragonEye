package org.dr460nf1r3.dragoneye.core.logs.related

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.NAME_LABEL
import org.dr460nf1r3.dragoneye.core.alerts.SEVERITY_LABEL
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.isLabelName
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Duration

private val BEFORE_START = Duration.ofHours(1)
private val AFTER_START = Duration.ofMinutes(15)

// They describe the alert. A stream with the same label means the severity of its lines.
private val OWN_LABELS = setOf(NAME_LABEL, SEVERITY_LABEL)

/** What the labels of the alert say about the thing that has the problem. */
public fun Alert.logMatchers(): List<LabelMatcher> =
    labels
        .filter { (name, value) -> name !in OWN_LABELS && value.isNotEmpty() }
        .map { (name, value) -> LabelMatcher(name, value) }

/** The cause is often before the start, because a rule can wait before it fires. */
public val Alert.logPeriod: TimeRange
    get() = TimeRange(start = startedAt - BEFORE_START, end = startedAt + AFTER_START)

/**
 * The LogQL selector from those [matchers] whose labels Loki has in the [range]. Null if no such selector exists or if
 * it accepts each stream, which Loki refuses.
 */
public suspend fun LogSource.selectorFor(
    matchers: List<LabelMatcher>,
    profile: Profile,
    source: String,
    range: TimeRange,
): Outcome<String?> =
    labelNames(profile, source, range).then { names ->
        val known = names.toSet()
        val query = BuilderQuery(matchers.filter { it.name in known && isLabelName(it.name) && it.isValid })
        Outcome.Success(query.takeIf { it.isRunnable }?.toString())
    }
