package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionFormTest {
    @Test
    fun `the address can have the version that a server documents`() {
        listOf(
            "models.example.org",
            " https://models.example.org/ ",
            "https://models.example.org/v1",
            "https://models.example.org/v1/",
        ).forEach { typed -> assertEquals(typed, "https://models.example.org", addressOf(typed)) }
        assertEquals("https://gateway.example.org/llm", addressOf("https://gateway.example.org/llm/v1"))
    }

    @Test
    fun `only an HTTPS address is a server`() {
        assertEquals(AddressProblem.MISSING, problemOf(" "))
        assertEquals(AddressProblem.NOT_HTTPS, problemOf("http://models.example.org"))
        assertEquals(AddressProblem.NOT_AN_ADDRESS, problemOf("https://models example"))
        assertEquals(AddressProblem.NOT_AN_ADDRESS, problemOf("https://me@models.example.org"))
        assertNull(problemOf("models.example.org:8443"))
    }

    @Test
    fun `another format keeps an own address and replaces the one of the provider`() {
        val own = ConnectionForm(address = "https://gateway.example.org")
        val cloud = ConnectionForm(address = FormFormat.ANTHROPIC.address)

        assertEquals(own.address, own.withFormat(FormFormat.OPENAI).address)
        assertEquals(FormFormat.OPENAI.address, cloud.withFormat(FormFormat.OPENAI).address)
    }

    @Test
    fun `the user sees one format for both requests of OpenAI`() {
        val form = LOCAL.toForm()

        assertEquals(FormFormat.OPENAI, form.format)
        assertEquals(ApiFormat.OPENAI_RESPONSES, form.toConnection(LOCAL.id, key = null).format)
    }

    private fun addressOf(typed: String) =
        ConnectionForm(address = typed).toConnection(ConnectionId("form"), key = null).address

    private fun problemOf(typed: String) = ConnectionForm(address = typed).problemOfAddress()
}
