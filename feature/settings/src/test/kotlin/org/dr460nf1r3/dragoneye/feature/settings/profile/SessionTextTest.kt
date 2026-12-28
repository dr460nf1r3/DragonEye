package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SessionTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a user without a name is shown with the login`() {
        val session = SessionState.SignedIn(UserIdentity(login = "dragon", displayName = " ", email = null))

        compose.setContent { Text(session.description()) }

        compose.onNodeWithText("Signed in as dragon").assertIsDisplayed()
    }

    @Test
    fun `a login that the phone cannot read is not shown as a sign-out`() {
        compose.setContent { Text(SessionState.Unreadable.description()) }

        compose.onNodeWithText("cannot read the login", substring = true).assertIsDisplayed()
    }
}
