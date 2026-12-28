package org.dr460nf1r3.dragoneye.wear.phone

import androidx.startup.InitializationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = WatchedPhone::class)
class WatchPresenceTest {
    private val graph = (RuntimeEnvironment.getApplication() as WatchedPhone).graph
    private val hasWatch get() = graph.surfaces.state.value.hasWatch

    /** The provider in the manifest starts it. Robolectric does not create the providers by itself. */
    @Test
    fun `the start of the process gives the alerts to the watch and refreshes them from then on`() {
        Robolectric.setupContentProvider(InitializationProvider::class.java)

        runBlocking {
            withTimeout(10.seconds) {
                graph.surfaces.state.first { it.hasWatch }
                graph.dataLayer.contents.first { it.isNotEmpty() }
            }
            assertEquals(setOf(SAMPLE_PROFILE.id), graph.outlet.items().keys)
        }
    }

    @Test
    fun `a watch that gets the app later has the alerts at once`() =
        runTest(UnconfinedTestDispatcher()) {
            graph.dataLayer.watches = emptySet()
            backgroundScope.launch { graph.presence().follow() }
            assertFalse(hasWatch)
            assertEquals("no request without a watch", 0, graph.reads)

            graph.dataLayer.watches = setOf(WATCH)

            assertTrue(hasWatch)
            assertEquals(setOf(SAMPLE_PROFILE.id), graph.outlet.items().keys)

            graph.dataLayer.watches = emptySet()
            assertFalse("the app is not on the watch any more", hasWatch)
        }

    @Test
    fun `a second watch costs no request, because the items are for each watch`() =
        runTest(UnconfinedTestDispatcher()) {
            graph.server.error = StackError.Unreachable
            backgroundScope.launch { graph.presence().follow() }
            val reads = graph.reads

            graph.dataLayer.watches = setOf(WATCH, "second watch")

            assertEquals(reads, graph.reads)
        }

    /** A phone that starts can be too slow for the first question. */
    @Test
    fun `Google Play services without an answer do not take the watch away`() =
        runTest(UnconfinedTestDispatcher()) {
            graph.surfaces.update { it.copy(hasWatch = true) }
            graph.dataLayer.watches = null

            backgroundScope.launch { graph.presence().follow() }

            assertTrue(hasWatch)
        }

    @Test
    fun `the app lock removes the names also if the phone does not know its watches`() =
        runTest(UnconfinedTestDispatcher()) {
            graph.phone.alerts.alerts(SAMPLE_PROFILE)
            graph.dataLayer.watches = null
            graph.phone.lock.setEnabled(true)

            backgroundScope.launch { graph.presence().follow() }

            val item = graph.outlet.items().getValue(SAMPLE_PROFILE.id)
            assertNull(item?.name)
            assertNull(item?.content?.details)
        }
}
