package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.serialization.Serializable

/** Decides which screen opens a query of the log. */
@Serializable
public enum class QueryLanguage { PROMQL, LOGQL }
