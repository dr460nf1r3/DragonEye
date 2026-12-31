package org.dr460nf1r3.dragoneye.feature.silences.action

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The writes that go on after the end of their screen. It ends with the process. */
internal class SilenceScope(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CoroutineScope by CoroutineScope(SupervisorJob() + dispatcher)
