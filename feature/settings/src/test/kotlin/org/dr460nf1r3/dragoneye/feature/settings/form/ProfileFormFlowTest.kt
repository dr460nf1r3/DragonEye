package org.dr460nf1r3.dragoneye.feature.settings.form

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.model.BearerToken
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.RedirectUri
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.settings.NO_RELAY
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelaySetup
import org.dr460nf1r3.dragoneye.feature.settings.saveChecks
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ProfileFormFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private val added = mutableListOf<Profile>()
    private val history = FakeAlertHistory { error("The relay has users") }
    private var answer: Outcome<RelayAccount> = Outcome.Failure(StackError.Forbidden("Not the token"))
    private val localNetwork = FakeLocalNetworkAccess()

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
        fillIn()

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
    fun `the user chooses the redirect URI that the provider accepts`() {
        openForm()
        fillIn()

        compose.onNodeWithText("Advanced").performScrollTo().performClick()
        compose.onNodeWithText("org.dr460nf1r3.dragoneye:/oauth2redirect").performScrollTo().assertIsSelected()
        compose.onNodeWithText("org.dr460nf1r3.dragoneye://oauth2redirect").performScrollTo().performClick()
        save()

        val login = compose.runOnIdle { added.single().login as LoginMethod.Oidc }
        assertEquals(RedirectUri.DOUBLE_SLASH, login.redirect)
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

    @Test
    fun `the user corrects the token of the relay and never sees the old one again`() {
        val tokens = FakeRelayTokens()
        openForm(RelaySetup(tokens, FakeRelayAccountSource { answer }, history))
        fillIn()
        compose.onNodeWithText("Relay token").assertDoesNotExist()
        type(label = "Relay URL", text = "relay.lab.example")
        type(label = "Relay token", text = "old")
        compose.onNodeWithText("Relay token").assert(hasMaskedText("old"))
        save()

        compose
            .onNodeWithText("The relay refused this token. The operator can have", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Relay token").assert(hasMaskedText(""))
        assertEquals(emptyList<Profile>(), added)

        answer = Outcome.Success(SAMPLE_ACCOUNT)
        type(label = "Relay token", text = "new")
        save()

        val profile = compose.runOnIdle { added.single() }
        assertEquals("https://relay.lab.example" to "new", profile.relayUrl to tokens.tokenOf(profile.id))
    }

    @Test
    @Config(qualifiers = "w400dp-h500dp")
    fun `the form scrolls back to a relay that refuses the token`() {
        openForm(RelaySetup(FakeRelayTokens(), FakeRelayAccountSource { answer }, history))
        fillIn()
        type(label = "Relay URL", text = "relay.lab.example")
        type(label = "Relay token", text = "old")
        compose.onNodeWithText("Acknowledgement").performScrollTo().performTextReplacement("20")

        save()

        compose.onNodeWithText("Relay not ready").assertIsDisplayed()
    }

    @Test
    fun `a typed token stays until the rest of the form is correct`() {
        openForm()
        type(label = "Relay URL", text = "relay.lab.example")
        type(label = "Relay token", text = "new")

        save()

        compose.onNodeWithText("Relay token").assert(hasMaskedText("new"))
    }

    @Test
    fun `the user continues without a relay that does not answer`() {
        answer = Outcome.Failure(StackError.Unreachable)
        openForm(RelaySetup(FakeRelayTokens(), FakeRelayAccountSource { answer }, history))
        type(label = "Name", text = "Lab")
        type(label = "Grafana URL", text = "grafana.lab.example")
        compose.onNodeWithText("Token of a service account").performScrollTo().performClick()
        type(label = "Relay URL", text = "relay.lab.example")
        type(label = "Relay token", text = "new")
        save()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onNodeWithText("Continue anyway").performScrollTo().performClick()

        assertEquals(listOf("Lab"), compose.runOnIdle { added.map { it.name } })
    }

    @Test
    fun `the user reads why the app needs the local network and can go on without it`() {
        localNetwork.blockedHosts += "grafana.lab.example"
        openForm()
        fillIn()
        save()

        compose.onNodeWithText("grafana.lab.example is in your local network", substring = true).assertIsDisplayed()
        assertEquals(emptyList<Profile>(), added)
        compose.onNodeWithText("Not now").performClick()

        assertEquals(listOf("Lab"), compose.runOnIdle { added.map { it.name } })
    }

    private fun openForm(relay: RelaySetup = NO_RELAY) {
        val viewModel =
            ProfileFormViewModel(
                id = null,
                profiles = FakeProfileStore(),
                sessions = FakeSessions(),
                relay = relay,
                checks = saveChecks(localNetwork),
                savedState = SavedStateHandle(),
            )
        compose.setContent {
            ProfileFormRoute(id = null, onBack = {}, onAdd = added::add, viewModel = viewModel)
        }
    }

    private fun fillIn() {
        type(label = "Name", text = "Lab")
        type(label = "Issuer URL", text = "auth.lab.example")
        type(label = "Client ID", text = "app")
        type(label = "Grafana URL", text = "grafana.lab.example")
    }

    private fun hasMaskedText(text: String) =
        SemanticsMatcher("has the hidden text '$text'") { node ->
            node.config[SemanticsProperties.InputText].text == text &&
                node.config.getOrElse(SemanticsProperties.IsPasswordObfuscated) { false }
        }

    private fun type(
        label: String,
        text: String,
    ) = compose.onNodeWithText(label).performScrollTo().performTextInput(text)

    private fun save() = compose.onNodeWithText("Save and sign in").performScrollTo().performClick()
}
