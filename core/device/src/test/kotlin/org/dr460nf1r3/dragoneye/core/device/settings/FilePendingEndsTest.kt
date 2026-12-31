package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FilePendingEndsTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val signOut = PendingEnd(ProfileId("home"), ProfileEnd.SIGNED_OUT)
    private val deletion = PendingEnd(ProfileId("work"), ProfileEnd.DELETED)

    private suspend fun inProcess(work: suspend (FilePendingEnds) -> Unit) {
        val process = Job()
        val settings = SettingsFiles(folder.root, CoroutineScope(process), FakeLogger())
        work(FilePendingEnds(settings.pendingEnds(), FakeLogger()))
        process.cancelAndJoin()
    }

    @Test
    fun `the next process knows what is left`() =
        runTest {
            inProcess { ends -> listOf(signOut, deletion).forEach { ends.add(it) } }
            inProcess { ends ->
                assertEquals(setOf(signOut, deletion), ends.ends.first())
                ends.remove(signOut)
            }
            inProcess { ends -> assertEquals(setOf(deletion), ends.ends.first()) }
        }

    /** The stores can need longer than the login, and the user can sign in again before that. */
    @Test
    fun `an ended login does not wait for the other data`() =
        runTest {
            val lateAnswer = PendingEnd(ProfileId("lab"), ProfileEnd.SESSION_ENDED)
            inProcess { ends -> listOf(signOut, deletion, lateAnswer).forEach { ends.add(it) } }
            inProcess { ends ->
                assertEquals(setOf(signOut.profile, deletion.profile), ends.profiles.first())
                assertEquals(setOf(signOut.profile), ends.signedOut.first())
                ends.onDeleted(setOf(signOut.profile))
            }
            inProcess { ends ->
                assertEquals(setOf(deletion.profile), ends.profiles.first())
                assertEquals(emptySet<ProfileId>(), ends.signedOut.first())
                assertEquals(setOf(signOut, deletion, lateAnswer), ends.ends.first())
            }
        }
}
