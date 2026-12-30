package org.dr460nf1r3.dragoneye.backup

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** The start of a process after a normal end. */
@OptIn(ExperimentalCoroutinesApi::class)
internal val NO_REPAIR = StartRepair(CoroutineScope(UnconfinedTestDispatcher())) {}
