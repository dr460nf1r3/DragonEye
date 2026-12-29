package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.ExternalResource

/**
 * Gives a view model a main thread with virtual time. A `runTest` in the same test shares the time. Declare it before
 * the other fields, because a view model without a main thread runs in the background.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcher(
    dispatcher: TestDispatcher = StandardTestDispatcher(),
) : ExternalResource() {
    init {
        Dispatchers.setMain(dispatcher)
    }

    override fun after() {
        Dispatchers.resetMain()
    }
}
