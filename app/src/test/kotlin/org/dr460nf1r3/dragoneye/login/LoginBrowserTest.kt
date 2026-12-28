package org.dr460nf1r3.dragoneye.login

import android.app.Activity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

private const val REDIRECT = "org.dr460nf1r3.dragoneye:/oauth2redirect?code=abc&state=xyz"
private val REQUEST =
    LoginRequest(
        authorizationUrl = "https://auth.example.org/authorize?client_id=app",
        redirectScheme = "org.dr460nf1r3.dragoneye",
    )

@RunWith(RobolectricTestRunner::class)
class LoginBrowserTest {
    private val ends = mutableListOf<BrowserEnd>()
    private val controller = Robolectric.buildActivity(ComponentActivity::class.java)
    private val browser = LoginBrowser(controller.get(), ends::add)
    private val activity = controller.setup().get()

    @Test
    fun `opens the page of the login and gives the redirect back`() {
        browser.open(REQUEST)
        val opened = shadowOf(activity).nextStartedActivity
        assertEquals(REQUEST.authorizationUrl, opened.dataString)

        shadowOf(activity).receiveResult(opened, Activity.RESULT_OK, Intent().setData(REDIRECT.toUri()))

        assertEquals(listOf(BrowserEnd.Redirect(REDIRECT)), ends)
    }

    @Test
    fun `a closed browser is no redirect`() {
        browser.open(REQUEST)

        val opened = shadowOf(activity).nextStartedActivity
        shadowOf(activity).receiveResult(opened, Activity.RESULT_CANCELED, null)

        assertEquals(listOf(BrowserEnd.Closed), ends)
    }

    @Test
    fun `reports a phone without a browser`() {
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)

        browser.open(REQUEST)

        assertEquals(listOf(BrowserEnd.Missing), ends)
    }
}
