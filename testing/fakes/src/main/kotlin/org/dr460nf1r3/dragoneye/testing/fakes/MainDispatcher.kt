package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.ExternalResource

/** Gives a view model a main thread with virtual time. A `runTest` in the same test shares the time. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcher(
    private val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : ExternalResource() {
    override fun before() {
        Dispatchers.setMain(dispatcher)
    }

    override fun after() {
        Dispatchers.resetMain()
    }
}
