package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.serialization.Serializable

/** The language of a query in the console and in the log. */
@Serializable
public enum class QueryLanguage { PROMQL, LOGQL }
