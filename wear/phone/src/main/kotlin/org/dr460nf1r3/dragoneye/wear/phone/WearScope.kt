package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The work for the watch, which goes on after the end of a service or an activity. */
internal class WearScope(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CoroutineScope by CoroutineScope(SupervisorJob() + dispatcher)
