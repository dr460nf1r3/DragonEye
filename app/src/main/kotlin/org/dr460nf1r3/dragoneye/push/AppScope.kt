package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier

/** The scope of the work that goes on when no screen is there. It ends with the process. */
@Qualifier
internal annotation class AppScope

internal fun scopeOfProcess(dispatcher: CoroutineDispatcher = Dispatchers.Default): CoroutineScope =
    CoroutineScope(SupervisorJob() + dispatcher)
