package org.dr460nf1r3.dragoneye.core.ui.share

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val ADDRESS = "content://org.example.shared/1/CPU.csv"

@RunWith(RobolectricTestRunner::class)
class SharingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var sharing: Sharing<String>

    @Before
    fun show() {
        compose.setContent { sharing = rememberSharing() }
        compose.waitForIdle()
    }

    @Test
    fun `the receiver can only read the one file`() {
        sharing.ask("table")
        sharing.open(ShareContent.Document(title = "CPU.csv", address = ADDRESS, type = "text/csv"))

        val sent = sentIntent()
        assertEquals("text/csv", sent?.type)
        assertEquals(
            ADDRESS.toUri(),
            sent?.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java),
        )
        assertEquals(ADDRESS.toUri(), sent?.clipData?.getItemAt(0)?.uri)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, sent?.flags)
    }

    @Test
    fun `a text has its subject`() {
        sharing.ask("alert")
        sharing.open(ShareContent.Words(title = "InstanceDown", text = "web-1 does not answer"))

        val sent = sentIntent()
        assertEquals("InstanceDown", sent?.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("web-1 does not answer", sent?.getStringExtra(Intent.EXTRA_TEXT))
        assertNull("the request is over", sharing.request)
    }

    /** With the app lock, the app is locked when the user comes back. */
    @Test
    fun `nothing opens after the user left the app`() {
        sharing.ask("table")
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        sharing.open(ShareContent.Document(title = "CPU.csv", address = ADDRESS, type = "text/csv"))

        assertNull(sentIntent())
    }

    private fun sentIntent(): Intent? {
        val chooser = shadowOf(compose.activity).nextStartedActivity ?: return null
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        return chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    }
}
