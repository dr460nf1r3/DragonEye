package org.dr460nf1r3.dragoneye.link

import android.content.Intent
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.login.loginRedirect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Wear OS sends only the address, and any app or web page can send another one. */
@RunWith(RobolectricTestRunner::class)
class WatchLinkTest {
    private val target = PhoneTarget(ProfileId("home"), Fingerprint("00000000000000a1"))

    @Test
    fun `the address of the watch leads to its alert or to the list`() {
        listOf(target, target.copy(alert = null)).forEach { assertEquals(Link.Watch(it), view(it.toUri()).link()) }
    }

    @Test
    fun `another address opens nothing`() {
        val start = "${PhoneTarget.SCHEME}://${PhoneTarget.HOST}"

        listOf(start, "$start/home/no-fingerprint", "https://alerts/home").forEach { assertNull(it, view(it).link()) }
        assertNull("no address", Intent(Intent.ACTION_VIEW).link())
        assertNull("another action", view(target.toUri()).setAction(Intent.ACTION_SEND).link())
    }

    @Test
    fun `a start from the recent apps does not repeat the link`() {
        assertNull(view(target.toUri()).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).link())
    }

    /** The activity gets both by the same action, and an unknown redirect ends a login that waits for its browser. */
    @Test
    fun `an address of the watch does not end a login`() {
        assertNull(view(target.toUri()).loginRedirect())
        assertNull(view("${PhoneTarget.SCHEME}://other").loginRedirect())
    }

    private fun view(address: String) = Intent(Intent.ACTION_VIEW, address.toUri())
}
