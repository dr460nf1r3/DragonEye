package org.dr460nf1r3.dragoneye.core.auth

import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.oidc.TokenAnswer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class JsonDataSerializerTest {
    private val tokens = JsonDataSerializer(serializer<TokenAnswer>(), TokenAnswer(accessToken = Secret("")))

    @Test
    fun `reports a damaged file without its content`() {
        listOf("", "{", """{"access_token":["secret"]}""", """{"access_token":secret""").forEach { text ->
            val exception = assertThrows(text, CorruptionException::class.java) { read(text) }

            assertFalse(exception.stackTraceToString(), "secret" in exception.stackTraceToString())
        }
    }

    @Test
    fun `reads the file of a newer version`() {
        assertEquals(Secret("a"), read("""{"access_token":"a","added_later":1}""").accessToken)
    }

    @Test
    fun `a class with a token does not show it as text`() {
        val answer = read("""{"access_token":"secret","refresh_token":"secret"}""")

        assertFalse("$answer", "=secret" in "$answer")
    }

    private fun read(text: String): TokenAnswer = runBlocking { tokens.readFrom(text.byteInputStream()) }
}
