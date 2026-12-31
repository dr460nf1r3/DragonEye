package org.dr460nf1r3.dragoneye.link

import android.content.Context
import android.content.Intent
import android.text.SpannableString
import androidx.test.core.app.ApplicationProvider
import org.dr460nf1r3.dragoneye.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TEXT = "https://grafana.example.org/d/nodes"

@RunWith(RobolectricTestRunner::class)
class SharedTextTest {
    private val share = Intent(Intent.ACTION_SEND).setType("text/plain")

    @Test
    fun `the app is in the share sheet for a text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val found = context.packageManager.queryIntentActivities(share.setPackage(context.packageName), 0)

        assertEquals(listOf(MainActivity::class.java.name), found.map { it.activityInfo.name })
    }

    @Test
    fun `a shared text is no other link`() {
        val shared = Intent(share).putExtra(Intent.EXTRA_TEXT, TEXT)

        assertEquals(TEXT, shared.sharedText())
        assertNull(shared.link())
        assertEquals("a formatted text", TEXT, shared.putExtra(Intent.EXTRA_TEXT, SpannableString(TEXT)).sharedText())
    }

    @Test
    fun `an intent without a text is an empty text`() {
        assertEquals("", share.sharedText())
        assertEquals("a number", "", Intent(share).putExtra(Intent.EXTRA_TEXT, 1).sharedText())
    }

    @Test
    fun `no other intent has a text, also not a start from the recent apps`() {
        val shared = Intent(share).putExtra(Intent.EXTRA_TEXT, TEXT)

        assertNull(Intent(shared).setAction(Intent.ACTION_VIEW).sharedText())
        assertNull(Intent(shared).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).sharedText())
    }
}
