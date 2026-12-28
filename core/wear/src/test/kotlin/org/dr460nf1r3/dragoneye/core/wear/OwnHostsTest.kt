package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** No spelling of the address of the server leaves the phone. */
@RunWith(Parameterized::class)
class OwnHostsTest(
    private val spelling: Spelling,
) {
    private val hosts = HOME.copy(grafanaUrl = spelling.server, login = LoginMethod.Password).hosts

    @Test
    fun `the word with the address is removed, and the others stay`() {
        assertEquals("See … now", "See ${spelling.word} now".cutTo(length = 200, hosts))
        assertTrue(hosts.areIn(spelling.word))
    }

    data class Spelling(
        private val name: String,
        val server: String,
        val word: String,
    ) {
        override fun toString() = name
    }

    companion object {
        private const val GRAFANA = "https://grafana.example.org"

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun spellings() = encoded() + written() + ofOtherServers()

        private fun encoded() =
            spellingsOf(
                server = GRAFANA,
                "percent" to "to=https%3A%2F%2Fgrafana.example.org%2Fd%2F1",
                "percent two times" to "to=https%253A%252F%252Fgrafana.example.org%252Fd",
                "percent too many times" to "to=%${"25".repeat(20)}2Fgrafana%2Eexample%2Eorg",
                "percent eight times" to "grafana%${"25".repeat(7)}2Eexample.org",
                "invisible character in percent" to "grafana%2\u200BEexample.org",
                "wide percent" to "grafana％2Eexample.org",
                "percent in lower case" to "https%3a%2f%2fgrafana.example.org",
                "percent for a letter" to "%67rafana.example%2Eorg",
                "percent after the name" to "grafana.example.org%3A443",
                "escape of JSON" to """https:\u002f\u002fgrafana.example.org\/d""",
                "escape of a shell" to """https:\x2f\x2fgrafana.example.org""",
                "entity of HTML" to "https:&#x2f;&#47;grafana&#46;example&#46;org",
                "quoted-printable" to "https:=2F=2Fgrafana=2Eexample.org",
            )

        private fun written() =
            spellingsOf(
                server = GRAFANA,
                "underscores" to "_grafana.example.org_",
                "markup" to "**grafana.example.org**",
                "upper case" to "GRAFANA.Example.ORG",
                "user and port" to "dragon:secret@grafana.example.org:3000/d/1",
                "dot at the end" to "grafana.example.org.:443",
                "subdomain" to "www.grafana.example.org",
                "wide letters" to "ｇrafana．example。org",
                "invisible characters" to "graf\u200Bana.exam\u00ADple.org",
            )

        private fun ofOtherServers() =

            spellingsOf(
                server = "https://grafana.example.org.",
                "dot in the settings" to "grafana.example.org",
            ) +
                spellingsOf(
                    server = "https://bücher.example",
                    "punycode of an IDN" to "xn--bcher-kva.example/d",
                    "IDN in percent" to "b%C3%BCcher.example",
                ) +
                spellingsOf(
                    server = "https://xn--bcher-kva.example",
                    "IDN of a punycode" to "Bücher.example",
                ) +
                spellingsOf(
                    server = "http://10.0.0.1:3000",
                    "IPv4 with a port" to "10.0.0.1:3000",
                ) +
                spellingsOf(
                    server = "http://[fd00::1]:3000",
                    "IPv6" to "[fd00::1]:3000",
                ) +
                spellingsOf(
                    server = "http://[fd00::1]",
                    "IPv6 without brackets" to "ip=fd00::1,",
                    "IPv6 without brackets, with a port" to "fd00::1:3000",
                    "long IPv6" to "FD00:0:0:0000:0:0:0:0001",
                ) +
                spellingsOf(
                    server = "http://[fd00:0:0:0:0:0:0:1]",
                    "short IPv6" to "fd00::1",
                ) +
                spellingsOf(
                    server = "http://10.0.0.1",
                    "IPv4 in IPv6" to "::ffff:10.0.0.1",
                ) +
                spellingsOf(
                    server = "http://grafana",
                    "one word without a scheme" to "//grafana/d/1",
                ) +
                spellingsOf(
                    server = "http://grafana:3000",
                    "one word in percent" to "to=http%3A%2F%2Fgrafana%3A3000",
                )

        private fun spellingsOf(
            server: String,
            vararg words: Pair<String, String>,
        ) = words.map { (name, word) -> Spelling(name, server, word) }
    }
}
