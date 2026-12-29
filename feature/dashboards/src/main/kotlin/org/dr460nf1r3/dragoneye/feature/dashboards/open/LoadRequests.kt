package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.Flow

/** Counts what the user asked for. */
internal data class LoadRequests(
    /** Each one loads the dashboard itself again. */
    val attempts: Flow<Int>,
    /** Each one loads only the data again. */
    val refreshes: Flow<Int>,
)
