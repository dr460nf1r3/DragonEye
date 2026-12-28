package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.exists
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.readText

/** Another connection is open the whole time, as that of the relay which runs. */
class UserCommandTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val output = mutableListOf<String>()
    private val tokenFile: Path by lazy { folder.root.toPath().resolve("token") }

    @Test
    fun `add creates a user with limits and shows only the token`() =
        relay { _, users ->
            run("add anna --group db --group web --matcher team=\"db\" --max-devices 3")

            val anna = users.withToken(RelayToken(output.single()))
            assertEquals("anna", anna?.name)
            assertEquals(UserLimits(listOf("db", "web"), ONLY_DB, maxDevices = 3), anna?.limits)
        }

    @Test
    fun `writes the token to a new file that only its owner can read`() =
        relay { _, users ->
            run("add anna --token-file $tokenFile")

            assertEquals(emptyList<String>(), output)
            assertEquals("rw-------", PosixFilePermissions.toString(tokenFile.getPosixFilePermissions()))
            val old = RelayToken(tokenFile.readText().trim())
            assertEquals("anna", users.withToken(old)?.name)

            listOf("add ben", "token anna").forEach { command ->
                assertRefused(command = "$command --token-file $tokenFile", reason = "exists already")
            }
            assertEquals("The old file and the old token stay", old.hash, RelayToken(tokenFile.readText().trim()).hash)
            assertNotNull(users.withToken(old))
            assertEquals(listOf("shared", "anna"), users.all().map { it.user.name })
        }

    @Test
    fun `a command that fails leaves no token file`() =
        runTest {
            run("add anna")

            assertRefused(command = "add anna --token-file $tokenFile", reason = "already a user")
            assertFalse(tokenFile.exists())
        }

    @Test
    fun `limit changes only what it names`() =
        relay { _, users ->
            run("add anna --group db --matcher team=\"db\" --max-devices 3")

            val steps =
                listOf(
                    "--group web" to UserLimits(listOf("web"), ONLY_DB, maxDevices = 3),
                    "--no-groups" to UserLimits(emptyList(), ONLY_DB, maxDevices = 3),
                    "--no-matchers" to UserLimits(maxDevices = 3),
                    "--max-devices default" to UserLimits(),
                )
            steps.forEach { (options, expected) ->
                run("limit anna $options")
                assertEquals(options, expected, users.named("anna").limits)
            }
            run("limit shared --max-devices 5")
            assertEquals(5, users.named("shared").limits.maxDevices)
        }

    @Test
    fun `token ends the old token and removes the devices`() =
        relay { devices, users ->
            run("add anna --group db")
            devices.save(users.named("anna"), PHONE)

            run("token anna")

            val (old, new) = output.map(::RelayToken)
            assertNull(users.withToken(old))
            assertEquals("anna", users.withToken(new)?.name)
            assertEquals("The limits stay", listOf("db"), users.named("anna").limits.groups)
            assertEquals(emptyList<Device>(), devices.all())
        }

    @Test
    fun `remove deletes the user, the token and the devices`() =
        relay { devices, users ->
            run("add anna")
            devices.save(users.named("anna"), PHONE)
            devices.save(TABLET, SUBSCRIPTION, NOW)

            run("remove anna")

            assertNull(users.withToken(RelayToken(output.single())))
            assertEquals(listOf(TABLET), devices.all().map(Device::id))
            run("remove shared")
            assertEquals(emptyList<Device>(), devices.all())
            assertRefused(command = "add shared", reason = "belongs to the user of the access token file")
        }

    @Test
    fun `list shows each user without a token`() =
        relay { devices, users ->
            run("add anna --group db --matcher team=\"db\" --max-devices 3")
            devices.save(users.named("anna"), PHONE)
            users.sawAt(users.named("anna"), NOW)
            output.clear()

            run("list")

            val expected =
                """
                NAME    LOGIN   GROUPS  MATCHERS   DEVICES  LAST REQUEST
                shared  shared  -       -          0/100    -
                anna    token   db      team="db"  1/3      2026-12-27T06:00:00Z
                """.trimIndent()
            assertEquals(expected, output.single())
        }

    @Test
    fun `refuses what it cannot do and changes nothing`() =
        relay { _, users ->
            run("add anna")
            val before = users.all()

            assertRefused(command = "add ben --group net", reason = "does not have the group net")
            assertRefused(command = "limit anna --group net", reason = "does not have the group net")
            assertRefused(command = "add ben --matcher team", reason = "not a matcher")
            assertRefused(command = "limit anna --matcher team=~\"(\"", reason = "not a matcher")
            assertRefused(command = "add anna", reason = "already a user anna")
            assertRefused(command = "add -ben", reason = "A name has")
            assertRefused(command = "add b!en", reason = "A name has")
            assertRefused(command = "token shared", reason = "ACCESS_TOKEN_FILE")
            assertRefused(command = "limit ben --no-groups", reason = "There is no user ben")
            assertRefused(command = "token ben", reason = "There is no user ben")
            assertRefused(command = "remove ben", reason = "There is no user ben")
            listOf("0", "1001", "x").forEach {
                assertRefused(command = "limit anna --max-devices $it", reason = "1 to 1000")
            }

            assertEquals(before, users.all())
        }

    @Test
    fun `refuses arguments that it does not understand`() =
        runTest {
            run("add anna")

            assertRefused(command = "limit anna", reason = "Name one limit or more")
            assertRefused(command = "limit anna --group db --no-groups", reason = "but not both")
            assertRefused(command = "limit anna --max-devices 1 --max-devices 2", reason = "only one time")
            assertRefused(command = "limit anna --group", reason = "--group needs a value")
            assertRefused(command = "limit anna --group --no-matchers", reason = "--group needs a value")
            assertRefused(command = "limit anna --token-file x", reason = "no option --token-file")
            assertRefused(command = "remove anna --force", reason = "no option --force")
            listOf("", "add", "delete anna", "list anna").forEach { assertRefused(command = it, reason = "Usage:") }
        }

    private fun relay(test: suspend (DeviceStore, UserStore) -> Unit) =
        devices(folder.root.toPath()) { devices ->
            UserStore(folder.root.toPath().resolve("relay.db")).use { users -> test(devices, users) }
        }

    private suspend fun run(command: String) {
        asOperator(folder.root.toPath()) {
            val user =
                UserCommand(
                    users = this,
                    scopes = GROUPS,
                    devices = DeviceLimits(),
                    clock = CLOCK,
                    write = output::plusAssign,
                )
            user.run(command.split(" "))
        }
    }

    private suspend fun assertRefused(
        command: String,
        reason: String,
    ) {
        val lines = output.size
        val error = isolated { run(command) }.exceptionOrNull()
        val message = (error as? IllegalArgumentException)?.message ?: throw AssertionError(command, error)
        assertTrue(message, reason in message)
        assertEquals("No token is visible", lines, output.size)
    }
}
