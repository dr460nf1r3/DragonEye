package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.jsonIn
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

// The umlaut is two signs here, and one sign in the password that encrypted the file.
private const val PASSWORD = "Dra\u0308chen feuer 1" // trufflehog:ignore

/** What the stores read from a file. */
@RunWith(RobolectricTestRunner::class)
class BackupContentTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun phone(name: String) = BackupPhone(RuntimeEnvironment.getApplication(), File(folder.root, name))

    /**
     * A script wrote the file from the texts of each key. A user can have such a file for years, so a test like this
     * may only get more files and never another one.
     */
    @Test
    fun `a file of the first format stays readable by each store`() =
        runTest {
            assertEquals(phone("old").fillFirstFormat().visible(), restored("format-1").visible())
        }

    @Test
    fun `a file with the templates of the silences stays readable`() =
        runTest {
            assertEquals(phone("old").fillWithTemplates().visible(), restored("format-1-templates").visible())
        }

    private suspend fun restored(name: String): BackupPhone {
        val file = checkNotNull(javaClass.getResource("/$name.dragoneye")).readBytes()
        val phone = phone(name)
        val opened = phone.backups.open(file, PASSWORD) as OpenedBackup.Ready
        assertEquals(Outcome.Success(Unit), phone.backups.restore(opened.backup))
        return phone
    }

    @Test
    fun `a value that no screen lets the user choose makes the file unreadable`() =
        runTest {
            val phone = phone("one").fill().fillAssistant()
            val file = phone.readableFile()
            val changes =
                listOf(
                    """"limit":1000""" to """"limit":1000000""",
                    """"leadMinutes":30""" to """"leadMinutes":31""",
                    """"pollingMinutes":30""" to """"pollingMinutes":1""",
                    """"value":"a|b"""" to """"value":"("""",
                    """"token":"account-secret"""" to """"token":"account\nsecret"""",
                    """"token":"relay-secret"""" to """"token":"relay secret"""",
                    """"clientId":"dragoneye"""" to """"clientId":"other"""",
                    """"minutes":30""" to """"minutes":0""",
                    """"start":"22:00"""" to """"start":"25:00"""",
                    """"ranAt":"2026""" to """"ranAt":"26""",
                    """"address":"https://models""" to """"address":"http://models""",
                    """"model":"small"""" to """"model":" """",
                    """"key":"$MODEL_KEY"""" to """"key":"model\nsecret"""",
                    """"id":"local"""" to """"id":"cloud"""",
                    """"mode":"dark"""" to """"mode":"later"""",
                )

            changes.forEach { (old, new) ->
                val changed = file.replaceFirst(oldValue = old, newValue = new)
                assertTrue("$old is not in the file", old in file)
                assertEquals(new, OpenedBackup.Unreadable, phone.backups.open(changed.encodeToByteArray(), null))
            }
        }

    @Test
    fun `more choices than a store keeps make the file unreadable`() =
        runTest {
            val phone = phone("one").fill()
            val file = phone.readableFile()
            val start = file.indexOf(""""node":""")
            val many = (1..100).joinToString("") { """"node$it":{},""" }
            val changed = file.take(start) + many + file.substring(start)

            assertNotNull(jsonIn(changed))
            assertEquals(OpenedBackup.Unreadable, phone.backups.open(changed.encodeToByteArray(), null))
        }

    private suspend fun BackupPhone.readableFile(): String =
        backups
            .create(password = null)
            .expectSuccess()
            .decodeToString()
}
