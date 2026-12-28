package org.dr460nf1r3.dragoneye

import android.content.Intent
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The link to the watch needs a library of Google, so this flavor has no part of it. */
@RunWith(RobolectricTestRunner::class)
class NoWatchTest {
    @Test
    fun `the app has no class of the link to the watch and of its library`() {
        val classes =
            listOf(
                "org.dr460nf1r3.dragoneye.wear.phone.WatchRequestService",
                "com.google.android.gms.wearable.Wearable",
            )

        classes.forEach { assertThrows(it, ClassNotFoundException::class.java) { Class.forName(it) } }
    }

    @Test
    fun `no activity opens the address of the watch`() {
        val address = PhoneTarget(SAMPLE_PROFILE.id, alert = null).toUri().toUri()
        val view = Intent(Intent.ACTION_VIEW, address).addCategory(Intent.CATEGORY_BROWSABLE)

        assertNull(RuntimeEnvironment.getApplication().packageManager.resolveActivity(view, 0))
    }
}
