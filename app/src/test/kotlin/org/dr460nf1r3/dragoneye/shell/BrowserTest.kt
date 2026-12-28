package org.dr460nf1r3.dragoneye.shell

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.AndroidUriHandler
import androidx.compose.ui.platform.UriHandler
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

private const val ADDRESS = "https://docs.example/"

@RunWith(RobolectricTestRunner::class)
class BrowserTest {
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private val browser = Browser(activity, AndroidUriHandler(activity))

    @Test
    fun `opens a link outside of the app`() {
        browser.openUri(ADDRESS)

        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW to ADDRESS, intent.action to intent.dataString)
    }

    @Test
    fun `a phone without a browser shows a message`() {
        shadowOf(activity.application).checkActivities(true)

        browser.openUri(ADDRESS)

        assertEquals("No app on this phone can open the link", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `an app that refuses the link shows a message`() {
        val refusing =
            object : UriHandler {
                override fun openUri(uri: String) = throw SecurityException()
            }

        Browser(activity, refusing).openUri(ADDRESS)

        assertEquals("No app on this phone can open the link", ShadowToast.getTextOfLatestToast())
    }
}
