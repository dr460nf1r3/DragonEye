package org.dr460nf1r3.dragoneye.core.ui.state

import android.Manifest
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.screens.PermissionDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ErrorStateTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val permission = PermissionDialog()
    private val calls = mutableListOf<String>()

    @Test
    fun `an unreachable server offers another attempt`() {
        show(StackError.Unreachable)

        compose.onNodeWithText("Try again").performClick()

        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `an ended session offers the login`() {
        show(StackError.SignedOut)

        compose.onNodeWithText("Sign in").performClick()

        assertEquals(listOf("sign in"), calls)
    }

    @Test
    fun `the answer of the server is part of the message`() {
        show(StackError.Server(status = 502, message = "bad gateway"))

        compose.onNodeWithText("The server answered with status 502. bad gateway").assertIsDisplayed()
    }

    @Test
    fun `a failed query shows the message of Grafana and not the status`() {
        show(StackError.QueryFailed("parse error: unclosed left parenthesis"))

        compose.onNodeWithText("Query failed").assertIsDisplayed()
        compose.onNodeWithText("parse error: unclosed left parenthesis").assertIsDisplayed()
    }

    /** The server repeats the query, which can have the name of a label that somebody else wrote. */
    @Test
    fun `a text of the server shows a sign that turns it, and it is not too long for the layout`() {
        show(StackError.QueryFailed("safe\u202Egpj.exe " + "x".repeat(200_000)))

        compose.onNodeWithText("""safe\u202Egpj.exe """ + "x".repeat(982) + "…").assertExists()
    }

    @Test
    fun `a refused value names its variable`() {
        show(StackError.ValueRefused(setOf("job", "host")))

        compose.onNodeWithText("Value not used").assertIsDisplayed()
        compose.onNodeWithText("job, host", substring = true).assertIsDisplayed()
    }

    @Test
    fun `variables that use each other are named in their order`() {
        show(StackError.VariableCycle(listOf("job", "host")))

        compose.onNodeWithText("Variables use each other").assertIsDisplayed()
        compose.onNodeWithText("job, host", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a full phone is not an error of the server`() {
        show(StackError.StorageFailed)

        compose.onNodeWithText("Not saved").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun `an answer that is too large says what the user can change`() {
        show(StackError.AnswerTooLarge)

        compose.onNodeWithText("Choose a shorter period", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the permission for the local network leads to another attempt`() {
        permission.isGranted = true
        show(StackError.LocalNetworkBlocked)

        compose.onNodeWithText("Allow access").performClick()

        assertEquals(listOf<Any?>(Manifest.permission.ACCESS_LOCAL_NETWORK), permission.requests)
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun `a refused permission leads to the settings of the app`() {
        show(StackError.LocalNetworkBlocked)

        compose.onNodeWithText("Allow access").performClick()
        compose.onNodeWithText("Open app settings").performScrollTo().performClick()

        assertEquals(emptyList<String>(), calls)
        assertEquals(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            shadowOf(compose.activity).nextStartedActivity.action,
        )
    }

    private fun show(error: StackError) {
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides permission) {
                ErrorState(error = error, onRetry = { calls += "retry" }, onSignIn = { calls += "sign in" })
            }
        }
    }
}
