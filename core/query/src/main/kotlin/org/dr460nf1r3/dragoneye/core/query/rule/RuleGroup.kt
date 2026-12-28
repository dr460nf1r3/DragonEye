package org.dr460nf1r3.dragoneye.core.query.rule

import java.time.Instant
import kotlin.time.Duration

/** Rules that Prometheus evaluates one after the other. */
public data class RuleGroup(
    val name: String,
    /** The file of the group. Two files can have a group with the same name. */
    val file: String,
    val interval: Duration,
    val evaluationDuration: Duration,
    val lastEvaluation: Instant?,
    val rules: List<Rule>,
)
