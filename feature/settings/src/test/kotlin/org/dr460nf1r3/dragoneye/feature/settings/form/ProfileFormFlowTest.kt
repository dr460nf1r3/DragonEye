package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileFormFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val added = mutableListOf<Profile>()

    @Test
    fun `the user adds a profile and corrects a mistake`() {
        openForm()

        type(label = "Name", text = "Lab")
        type(label = "Client ID", text = "dragoneye")
        type(label = "Grafana URL", text = "grafana.lab.example")
        save()
        compose.onAllNodesWithText("Enter a value").assertCountEquals(1)
        assertEquals(emptyList<Profile>(), added)

        type(label = "Issuer URL", text = "auth.lab.example")
        save()

        val login = compose.runOnIdle { added.single().login as LoginMethod.Oidc }
        assertEquals("https://auth.lab.example", login.issuer)
    }

    @Test
    fun `the advanced settings are closed until the user opens them`() {
        openForm()
        compose.onNodeWithText("Scopes").assertDoesNotExist()
        type(label = "Name", text = "Lab")
        type(label = "Issuer URL", text = "auth.lab.example")
        type(label = "Client ID", text = "app")
        type(label = "Grafana URL", text = "grafana.lab.example")

        compose.onNodeWithText("Advanced").performScrollTo().performClick()
        compose.onNodeWithText("ID token").performScrollTo().performClick()
        compose.onNodeWithText("Add parameter").performScrollTo().performClick()
        type(label = "Parameter", text = "audience")
        type(label = "Value", text = "grafana")
        save()

        val login = compose.runOnIdle { added.single().login as LoginMethod.Oidc }
        assertEquals(BearerToken.ID to mapOf("audience" to "grafana"), login.bearer to login.parameters)
    }

    @Test
    fun `the switch for user certificates shows its warning`() {
        openForm()

        compose.onNodeWithText("Trust user certificates").performScrollTo().performClick()

        compose.onNodeWithText("Less protection").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a profile with a password needs no OIDC provider`() {
        openForm()

        type(label = "Name", text = "Lab")
        type(label = "Grafana URL", text = "grafana.lab.example")
        compose.onNodeWithText("User and password").performScrollTo().performClick()
        compose.onNodeWithText("Issuer URL").assertDoesNotExist()
        save()

        assertEquals(listOf<LoginMethod>(LoginMethod.Password), compose.runOnIdle { added.map { it.login } })
    }

    private fun openForm() {
        val viewModel =
            ProfileFormViewModel(
                id = null,
                profiles = FakeProfileStore(),
                sessions = FakeSessions(),
                savedState = SavedStateHandle(),
            )
        compose.setContent {
            ProfileFormRoute(id = null, onBack = {}, onAdd = added::add, viewModel = viewModel)
        }
    }

    private fun type(
        label: String,
        text: String,
    ) = compose.onNodeWithText(label).performScrollTo().performTextInput(text)

    private fun save() = compose.onNodeWithText("Save and sign in").performScrollTo().performClick()
}
