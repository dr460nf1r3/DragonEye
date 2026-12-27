package org.dr460nf1r3.dragoneye.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A JSON parser quotes the file in its error, so each test of an error also looks for the key in the stack trace. */
class FcmProjectTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `reads the key and the app of DragonEye`() {
        val project = read()

        assertEquals(FCM_APP, project.app)
        assertEquals(PROJECT, project.account.projectId)
        assertEquals("https://oauth2.googleapis.com/token", "${project.account.tokenUri}")
    }

    /** The app file is not a secret, so each user can read it. */
    @Test
    fun `refuses a key that everybody can read`() {
        read(appPermissions = "rw-r--r--", accountPermissions = "rw-r-----")

        assertRefused(reason = "chmod o=") { read(accountPermissions = "rw-r--r--") }
    }

    /** Somebody on the way could take the signed request and get an access token with it. */
    @Test
    fun `asks for an access token only over HTTPS`() {
        listOf("http://oauth2.googleapis.com/token", "https:/token", "token", "a b", "https://u@host/").forEach {
            assertRefused(reason = "token_uri") { read(account = serviceAccountJson("token_uri" to it)) }
        }
    }

    @Test
    fun `refuses a file that is not the key of a service account`() {
        val names = listOf("project_id", "private_key_id", "private_key", "client_email", "token_uri")
        val broken =
            names.map { serviceAccountJson(it to null) } +
                serviceAccountJson("private_key" to PEM_LINES.drop(1).joinToString("\n")) +
                serviceAccountJson("private_key" to "") +
                serviceAccountJson("project_id" to "a/../b") +
                serviceAccountJson().dropLast(1) +
                listOf("", "[]", googleServicesJson())

        broken.forEach { assertRefused(reason = "is not the key of a service account") { read(account = it) } }
    }

    @Test
    fun `refuses a file without the app of DragonEye`() {
        val broken =
            listOf(
                googleServicesJson(application = "org.example"),
                googleServicesJson(keys = "[]"),
                googleServicesJson(keys = """[{ "current_key": "" }]"""),
                serviceAccountJson(),
                "",
            )

        broken.forEach { assertRefused(reason = "org.dr460nf1r3.dragoneye") { read(app = it) } }
    }

    /** The app ignores such values, so the operator would wait for a notification that never comes. */
    @Test
    fun `refuses the values that the Firebase SDK does not accept`() {
        val broken =
            listOf(
                googleServicesJson(project = ""),
                googleServicesJson(number = " "),
                googleServicesJson(applicationId = "1-42-android-1f"),
                googleServicesJson(keys = """[{ "current_key": "${PUBLIC_KEY.drop(1)}" }]"""),
            )

        broken.forEach { assertRefused(reason = "org.dr460nf1r3.dragoneye") { read(app = it) } }
    }

    @Test
    fun `takes the first key that the Firebase SDK accepts`() {
        val keys = """[{ "current_key": "old" }, { "current_key": "$PUBLIC_KEY" }]"""

        assertEquals(FCM_APP, read(app = googleServicesJson(keys = keys)).app)
    }

    /** The phone would register with one project, and the relay would send with the other one. */
    @Test
    fun `both files need the same project`() {
        assertRefused(reason = "another-project") { read(app = googleServicesJson(project = "another-project")) }
    }

    private fun read(
        account: String = serviceAccountJson(),
        app: String = googleServicesJson(),
        accountPermissions: String = "rw-------",
        appPermissions: String = "rw-------",
    ) = FcmProject.read(
        FcmFiles(
            serviceAccount = folder.fileOf(content = account, permissions = accountPermissions),
            app = folder.fileOf(content = app, permissions = appPermissions),
        ),
    )

    private fun assertRefused(
        reason: String,
        read: () -> Unit,
    ) {
        val error = assertThrows(IllegalArgumentException::class.java) { read() }
        assertTrue(error.message, reason in error.message.orEmpty())
        val trace = error.stackTraceToString()
        PEM_LINES.forEach { assertFalse("The trace has the key", it.take(16) in trace) }
    }
}
