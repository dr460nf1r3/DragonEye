package org.dr460nf1r3.dragoneye.login

import android.content.Intent
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val REDIRECT = "org.dr460nf1r3.dragoneye:/oauth2redirect?code=abc&state=xyz"

@RunWith(RobolectricTestRunner::class)
class LoginRedirectTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `the redirect of a browser opens the activity`() {
        RedirectUri.entries.map { "${it.address}?code=abc&state=xyz" }.forEach { address ->
            val redirect = Intent(Intent.ACTION_VIEW, address.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

            val target = context.packageManager.resolveActivity(redirect, 0)

            assertEquals(address, MainActivity::class.java.name, target?.activityInfo?.name)
            assertEquals(address, redirect.loginRedirect())
        }
    }

    @Test
    fun `a normal start has no redirect`() {
        assertNull(Intent(Intent.ACTION_MAIN).loginRedirect())
    }

    @Test
    fun `a start from the recent apps does not repeat the redirect`() {
        val repeated =
            Intent(Intent.ACTION_VIEW, REDIRECT.toUri()).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertNull(repeated.loginRedirect())
    }
}
