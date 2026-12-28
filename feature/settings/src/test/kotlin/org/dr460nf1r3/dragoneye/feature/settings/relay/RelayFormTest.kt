package org.dr460nf1r3.dragoneye.feature.settings.relay

import org.dr460nf1r3.dragoneye.feature.settings.HOME
import org.dr460nf1r3.dragoneye.feature.settings.RELAY_URL
import org.dr460nf1r3.dragoneye.feature.settings.form.FormField
import org.dr460nf1r3.dragoneye.feature.settings.form.FormProblem
import org.dr460nf1r3.dragoneye.feature.settings.form.problems
import org.dr460nf1r3.dragoneye.feature.settings.form.toForm
import org.dr460nf1r3.dragoneye.feature.settings.form.toProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class RelayFormTest {
    private val form = HOME.toForm()

    @Test
    fun `the relay is optional`() {
        assertEquals(null, problemOf(" "))
        assertEquals(null, form.copy(relayUrl = " ").toProfile(HOME.id, HOME).relayUrl)
    }

    @Test
    fun `a stored address comes back and a typed one gets its scheme`() {
        assertEquals(RELAY_URL, HOME.copy(relayUrl = RELAY_URL).toForm().relayUrl)
        assertEquals(RELAY_URL, form.copy(relayUrl = " relay.example.org ").toProfile(HOME.id, HOME).relayUrl)
    }

    @Test
    fun `only an address with encryption is permitted`() {
        assertEquals(FormProblem.NOT_HTTPS, problemOf("http://relay.example.org"))
        assertEquals(FormProblem.NOT_AN_ADDRESS, problemOf("relay example"))
    }

    /** The app refuses each request of a profile whose Grafana and relay are on the same server. */
    @Test
    fun `the relay needs another host or port than Grafana`() {
        listOf("grafana.example.org", "https://GRAFANA.example.org:443/relay", form.grafanaUrl).forEach {
            assertEquals(it, FormProblem.SAME_SERVER, problemOf(it))
        }
        listOf("grafana.example.org:9095", "relay.example.org").forEach { assertEquals(it, null, problemOf(it)) }
    }

    @Test
    fun `a wrong address of Grafana is only a problem of Grafana`() {
        val problems = form.copy(grafanaUrl = "a b", relayUrl = RELAY_URL).problems()

        assertEquals(mapOf(FormField.GRAFANA_URL to FormProblem.NOT_AN_ADDRESS), problems)
    }

    private fun problemOf(relayUrl: String) = form.copy(relayUrl = relayUrl).problems()[FormField.RELAY_URL]
}
