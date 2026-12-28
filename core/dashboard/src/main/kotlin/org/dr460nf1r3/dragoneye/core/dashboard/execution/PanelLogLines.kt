package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.logs.isFromLoki
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.logs.logql.hasLineContent

/**
 * A log line is data of the user, so the device must not store an answer with a part of one. This is the only rule for
 * it, and each place that stores an answer uses it. The [targets] are the queries as the server got them.
 */
internal fun Panel.hasLogLines(
    targets: List<Target>,
    data: PanelData,
): Boolean = canHaveLogLines(targets) || data.frames.any { it.isFromLoki() }

/**
 * The part of the rule that needs no answer. An expression gives the answer of a query under its own name, so one such
 * query is enough.
 */
internal fun Panel.canHaveLogLines(targets: List<Target>): Boolean =
    content is PanelContent.Logs ||
        targets.any { if (it.loki == null) it.hasUnknownSource else hasLineContent(it.expression) }
