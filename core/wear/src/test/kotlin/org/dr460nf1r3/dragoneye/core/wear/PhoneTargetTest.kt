package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val START = "org.dr460nf1r3.dragoneye.watch://alerts"

class PhoneTargetTest {
    private val profile = ProfileId("3f0b8a52-3c7e-4c0b-9a57-1d2f6f6a0b11")

    @Test
    fun `the phone reads the link of the watch`() {
        val list = PhoneTarget(profile, alert = null)
        val alert = PhoneTarget(profile, DISK)

        assertEquals("$START/${profile.value}", list.toUri())
        assertEquals("$START/${profile.value}/00000000000000a1", alert.toUri())
        assertEquals(listOf(list, alert), listOf(list, alert).map { PhoneTarget.parse(it.toUri()) })
    }

    /** Each web page can open such a link. */
    @Test
    fun `everything else is no link`() {
        listOf(
            "",
            START,
            "$START/",
            "$START/home/",
            "$START/home/a1",
            "$START/home/00000000000000A1",
            "$START/home/00000000000000a1/delete",
            "$START/ho me",
            "$START/home?alert=00000000000000a1",
            "$START/${"a".repeat(65)}",
            "org.dr460nf1r3.dragoneye://alerts/home",
            "https://alerts/home",
        ).forEach { assertNull(it, PhoneTarget.parse(it)) }
    }

    @Test
    fun `a path belongs to one profile`() {
        assertEquals("/alerts/home", WatchPaths.itemOf(HOME.id))
        assertEquals(HOME.id, WatchPaths.profileOf("/alerts/home"))
        listOf("/alerts/", "/proof", "/request").forEach { assertNull(it, WatchPaths.profileOf(it)) }
    }

    @Test
    fun `a fingerprint is a number of 64 bits`() {
        val values = listOf("00000000000000a1", "a1", "00000000000000a1 ", "../../silences/x")
        assertEquals(listOf(true, false, false, false), values.map { Fingerprint(it).isValid })
    }
}
