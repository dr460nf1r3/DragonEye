package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import javax.inject.Singleton

private const val QUERIES_AT_ONCE = 4

/** A dashboard with many panels and annotations would send all of its queries to the server at the same time. */
@Singleton
internal class QueryPermits
    @Inject
    constructor() {
        private val permits = Semaphore(QUERIES_AT_ONCE)

        suspend fun <T> run(query: suspend () -> T): T = permits.withPermit { query() }
    }
