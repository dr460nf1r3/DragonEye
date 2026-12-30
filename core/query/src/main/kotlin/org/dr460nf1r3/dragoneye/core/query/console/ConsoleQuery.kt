package org.dr460nf1r3.dragoneye.core.query.console

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage

/**
 * What the console shows. A link into the console is one of these, so it needs no other type.
 *
 * The state of the screen from an older version of the app has no [language] and no [source].
 */
@Serializable
public data class ConsoleQuery(
    val expression: String = "",
    val mode: Mode = Mode.TABLE,
    /** The period of the graph. The table has the values at its end. */
    val window: TimeWindow = TimeWindow(from = "now-1h", to = "now"),
    val language: QueryLanguage = QueryLanguage.PROMQL,
    /**
     * The UID of another Loki data source, from a link. Null is the one of the profile. It is only valid for the
     * profile that was active for the link, because another stack can have an unrelated data source with the same UID.
     */
    val source: String? = null,
) {
    /** The query gives log lines, which the console cannot draw. */
    public val isForLines: Boolean
        get() = language == QueryLanguage.LOGQL && resultOf(expression) == QueryResult.LINES

    @Serializable
    public enum class Mode {
        /** An instant query. */
        TABLE,

        /** A range query. */
        GRAPH,
    }
}

/** The UID of the data source for the query. Null if the [profile] has none for its language. */
public fun ConsoleQuery.sourceIn(profile: Profile): String? =
    when (language) {
        QueryLanguage.PROMQL -> profile.prometheusUid
        QueryLanguage.LOGQL -> source ?: profile.lokiUid
    }
