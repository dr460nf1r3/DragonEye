package org.dr460nf1r3.dragoneye.architecture

import org.junit.Test

/** The login of the stack never goes to the server of a model, and the key of a model goes nowhere else. */
class AssistantAccessTest {
    @Test
    fun `the client of a model does not know the login`() {
        filesIn(CLIENT).assertNone("Put a port into core:assistant, as ModelTrust") {
            it.importsAnyOf("org.dr460nf1r3.dragoneye.core.auth.")
        }
    }

    /** A shared client could bring the login, the cookies or the certificates of a profile to the model. */
    @Test
    fun `the client of a model makes its own HTTP client`() {
        val shared = Regex(""":\s*(OkHttpClient|Call\.Factory)\b""")
        filesIn(CLIENT).assertNone("Create the client in ModelConnector") { shared.containsMatchIn(it.text) }
    }

    @Test
    fun `only the assistant and its storage know the key of a model`() {
        productionFiles.assertNone("Use the ID of the connection") {
            it.gradlePath !in KEY_OWNERS && "$PORTS.ApiKey" in it.text
        }
    }

    private companion object {
        const val CLIENT = ":data:assistant"
        const val PORTS = "org.dr460nf1r3.dragoneye.core.assistant.connection"

        /** Only tests use the contract for the settings of `:testing:fakes`. */
        val KEY_OWNERS = setOf(CLIENT, ":core:assistant", ":core:device", ":feature:assistant", ":testing:fakes")
    }
}
