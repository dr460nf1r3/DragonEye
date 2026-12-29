package org.dr460nf1r3.dragoneye.core.ui.address

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.dr460nf1r3.dragoneye.core.model.isWebAddress
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebPageTest {
    @Test
    fun `the host is the part that decides where the address leads`() {
        val hosts =
            mapOf(
                "https://wiki.example.org/down?x=1#top" to "wiki.example.org",
                "HTTPS://Wiki.Example.org:8443" to "wiki.example.org",
                "https://grafana.example.org@evil.example/d/1" to "evil.example",
                "https://grafana.example.org:pw@x@evil.example?@good.example" to "evil.example",
                "https://evil.example#@good.example" to "evil.example",
                "http://192.168.1.4:3000/" to "192.168.1.4",
                "http://[2001:db8::1]:3000/" to "[2001:db8::1]",
            )

        assertEquals(hosts, hosts.mapValues { (address, _) -> webPageAt(address)?.host })
    }

    /** Android finds no browser for a scheme in upper case. */
    @Test
    fun `the scheme and the host are in lower case, and the rest stays as it is`() {
        val addresses =
            mapOf(
                "HTTPS://Wiki.Example.org:8443/Down?X=1#Top" to "https://wiki.example.org:8443/Down?X=1#Top",
                "Http://User:Pw@Example.org" to "http://User:Pw@example.org",
                "https://wiki.example.org/a" to "https://wiki.example.org/a",
            )

        assertEquals(addresses, addresses.mapValues { (address, _) -> webPageAt(address)?.address })
    }

    @Test
    fun `a host outside of ASCII opens under the name that the user reads`() {
        val page =
            WebPage(
                address = "https://xn--strae-oqa.example/größe",
                host = "xn--strae-oqa.example",
                writtenHost = "straße.example",
                isEncrypted = true,
            )

        assertEquals(page, webPageAt("https://straße.example/größe"))
        assertEquals("xn--pple-43d.example", webPageAt("https://\u0430pple.example")?.host)
        assertEquals("evil.example", webPageAt("https://\uFF45vil\u3002example")?.host)
    }

    @Test
    fun `only http is not encrypted`() {
        assertEquals(
            listOf(true, false),
            listOf("https://a.example", "http://a.example").map { webPageAt(it)?.isEncrypted },
        )
    }

    /** A browser reads some of these in another way than the user or the app. */
    @Test
    fun `an address that is not clearly a web page is refused`() {
        val refused =
            listOf(
                "",
                "intent://scan#Intent;scheme=zxing;end",
                "javascript:alert(1)//https://a.example",
                "http\u017F://a.example",
                "https://a.example:\uFF18\uFF10/",
                "https://a.example/a\u00A0b",
                "https://a.example/a\u2003b",
                "file:///etc/hosts",
                "market://details?id=a",
                " https://a.example",
                "/alerting/list",
                "https:a.example",
                "https://",
                "https:///a.example",
                "https://a.example\\@evil.example",
                "https://a.example/\nb",
                "https://a.example/\u202Egpj.exe",
                "https://a\u200B.example",
                "https://%65vil.example",
                "https://a.example:port",
            )

        assertEquals(emptyList<String>(), refused.filter { webPageAt(it) != null })
    }

    /** Android ends an app that sends about a megabyte to another one. */
    @Test
    fun `an address of more than the usual length is refused`() {
        val address = "https://a.example/"

        assertEquals(
            listOf(true, false),
            listOf(2_048, 2_049).map { isWebAddress(address.padEnd(it, 'a')) },
        )
    }
}
