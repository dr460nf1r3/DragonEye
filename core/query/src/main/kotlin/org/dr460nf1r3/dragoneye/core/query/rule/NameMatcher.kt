package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

private val SPECIAL = Regex("""[\\.+*?()|\[\]\{\}^$]""")

/** The matcher of a selector for the alerts of these rules. A name is a text and not a pattern. */
public fun List<ChartRule>.nameMatcher(): String {
    val names = map { it.rule.name }.distinct().joinToString("|") { name -> SPECIAL.replace(name) { "\\${it.value}" } }
    return LabelMatcher(name = "alertname", value = names, operation = LabelMatcher.Operation.MATCHES).toString()
}
