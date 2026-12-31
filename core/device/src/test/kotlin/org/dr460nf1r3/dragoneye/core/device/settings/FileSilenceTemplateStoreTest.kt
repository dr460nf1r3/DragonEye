package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.SilenceTemplateStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class FileSilenceTemplateStoreTest : SilenceTemplateStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private val user = MutableStateFlow<String?>("dragon")
    private val profiles = FakeProfileStore(SAMPLE_PROFILE.copy(id = home), SAMPLE_PROFILE.copy(id = work))
    override val store by lazy { open() }

    private fun open() =
        FileSilenceTemplateStore(phone.storage(), phone.logger, StoredProfileOwners(profiles, { user }))

    override fun breakWrites() = check(phone.blockWrites(FILE))

    override fun repairWrites() = check(phone.permitWrites(FILE))

    @Test
    fun `the next process has the templates, and nobody can read them in the file`() =
        runTest {
            add(home, "Reboot")
            assertTrue(phone.content().none { file -> listOf("Reboot", "web-1", "dragon").any { it in file } })
            phone.restart()

            assertEquals(listOf(template("Reboot")), open().templates(home).first())
        }

    @Test
    fun `a sign-out keeps the templates for their user, and the end of the profile deletes them`() =
        runTest {
            add(work, "Backup")
            val left =
                ProfileEnd.entries.associateWith { end ->
                    add(home, "Reboot")
                    store.forget(home, end)
                    names().size
                }

            val expected = ProfileEnd.entries.associateWith { if (it == ProfileEnd.DELETED || it == MOVED) 0 else 1 }
            assertEquals(expected, left)
            assertEquals(listOf("Backup"), entries(work).first())
        }

    @Test
    fun `another user sees no template and does not remove the ones of the first`() =
        runTest {
            add(home, "Reboot")

            user.value = "kim"
            assertEquals(emptyList<String>(), names())
            add(home, "Backup")
            user.value = null
            assertEquals(emptyList<String>(), names())
            assertEquals(Outcome.Failure(StackError.SignedOut), add(home, "Upgrade"))
            user.value = "dragon"

            assertEquals(listOf("Reboot"), names())
        }

    private suspend fun names() = entries(home).first()

    private companion object {
        const val FILE = "silence-templates"
        val MOVED = ProfileEnd.MOVED
    }
}
