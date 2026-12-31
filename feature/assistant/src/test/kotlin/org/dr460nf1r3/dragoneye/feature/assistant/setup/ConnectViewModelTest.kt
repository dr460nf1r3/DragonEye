package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.KeyHeader
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.feature.assistant.SAMPLE_KEY
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeModelClient
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MODEL_HOST = "models.home.example.org"

@RunWith(RobolectricTestRunner::class)
class ConnectViewModelTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    private val home = SAMPLE_PROFILE.id
    private val client = FakeModelClient()
    private val localNetwork = FakeLocalNetworkAccess()
    private val savedState = SavedStateHandle()
    private var settings = FakeAssistantSettings()
    private val own = FakeProfileStore(SAMPLE_PROFILE).own()
    private val ConnectViewModel.editing get() = state.value as ConnectState.Editing

    @Test
    fun `nothing is stored before the user agrees to the server`() =
        runTest {
            val viewModel = viewModel()
            viewModel.fill()
            viewModel.check()

            assertEquals(ConnectStep.Warning("api.anthropic.com"), viewModel.editing.step)
            assertTrue(settings.connections.value.isEmpty())

            viewModel.confirm()

            val saved = settings.connections.value.single()
            assertEquals(CLOUD.copy(id = saved.id), saved)
            assertEquals(saved.id, settings.choiceOf(home).connection)
            assertTrue(viewModel.key.text.isEmpty())
        }

    @Test
    fun `a refusal of the warning leaves the assistant off`() {
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.check()
        viewModel.dismiss()
        viewModel.confirm()

        assertNull(viewModel.editing.step)
        assertTrue(settings.connections.value.isEmpty())
        assertEquals(AssistantChoice(), settings.choiceOf(home))
    }

    @Test
    fun `the app stores the request that the check found`() {
        client.onCheck = { ConnectionCheck.Works(it.copy(format = ApiFormat.OPENAI_CHAT)) }
        val viewModel = viewModel()
        viewModel.fill(ConnectionForm(FormFormat.OPENAI, address = LOCAL.address, model = LOCAL.model), key = "")
        viewModel.check()
        viewModel.confirm()

        assertEquals(ApiFormat.OPENAI_RESPONSES, client.checked.single().format)
        assertEquals(
            LOCAL.copy(
                id =
                    settings.connections.value
                        .single()
                        .id,
            ),
            settings.connections.value.single(),
        )
    }

    @Test
    fun `an incomplete form sends nothing`() {
        val viewModel = viewModel()
        viewModel.check()

        assertEquals(AddressProblem.MISSING, viewModel.editing.addressProblem)
        assertTrue(viewModel.editing.isModelMissing)

        viewModel.change(ConnectionForm(address = "http://$MODEL_HOST", model = "llama"))

        assertEquals(AddressProblem.NOT_HTTPS, viewModel.editing.addressProblem)
        assertFalse(viewModel.editing.isModelMissing)

        viewModel.openModels()

        assertTrue(client.checked.isEmpty() && client.listed.isEmpty())
    }

    @Test
    fun `a failed check keeps the form and never shows the key`() {
        client.onCheck = { ConnectionCheck.Failed(ModelFailure.Server(status = 400, message = "Bad $SAMPLE_KEY!")) }
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.check()

        val failure = ModelFailure.Server(status = 400, message = "Bad …!")
        assertEquals(ConnectFailure.OfServer(failure), viewModel.editing.failure)
        assertEquals(SAMPLE_KEY, viewModel.key.text.toString())
        assertTrue(settings.connections.value.isEmpty())

        viewModel.change(viewModel.editing.form.copy(model = "other"))

        assertNull(viewModel.editing.failure)
    }

    @Test
    fun `a change stops the check of the old values`() {
        client.onCheck = { awaitCancellation() }
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.check()
        assertEquals(ConnectStep.Checking, viewModel.editing.step)

        viewModel.change(viewModel.editing.form.copy(model = "other"))

        assertNull(viewModel.editing.step)
    }

    @Test
    fun `the page asks once for the local network and goes on without it`() {
        localNetwork.blockedHosts += MODEL_HOST
        client.onCheck = { ConnectionCheck.Failed(ModelFailure.Unreachable) }
        val viewModel = viewModel()
        viewModel.fill(LOCAL.toForm(), key = "")
        viewModel.check()

        assertEquals(ConnectStep.AskLocalNetwork(MODEL_HOST), viewModel.editing.step)
        assertTrue(client.checked.isEmpty())

        viewModel.continueAfterQuestion()

        assertEquals(1, client.checked.size)
        assertEquals(ConnectFailure.OfPhone(StackError.LocalNetworkBlocked), viewModel.editing.failure)

        viewModel.check()

        assertEquals(2, client.checked.size)
    }

    @Test
    fun `the list of the server gives the model`() {
        client.onModels = { ModelList.Known(listOf("first", "second")) }
        val viewModel = viewModel()
        viewModel.fill(CLOUD.toForm().copy(model = ""))
        viewModel.openModels()

        assertEquals(ModelList.Known(listOf("first", "second")), viewModel.editing.models?.list)
        assertEquals(CLOUD.key, client.listed.single().key)

        viewModel.change(viewModel.editing.form.copy(model = "second"))

        assertEquals("second", viewModel.editing.form.model)
        assertNull(viewModel.editing.models)
    }

    @Test
    fun `a list that the user closes does not come back`() {
        client.onModels = { awaitCancellation() }
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.openModels()
        assertEquals(ConnectState.Models(), viewModel.editing.models)

        viewModel.dismiss()

        assertNull(viewModel.editing.models)
    }

    @Test
    fun `a connection of the phone only needs the agreement`() {
        settings = FakeAssistantSettings(CLOUD)
        val viewModel = viewModel()
        assertEquals(listOf(CLOUD.id), viewModel.editing.offered.map { it.id })

        viewModel.offer(CLOUD.id)

        assertEquals(ConnectStep.Warning("api.anthropic.com"), viewModel.editing.step)
        assertNull(settings.choiceOf(home).connection)

        viewModel.confirm()

        assertEquals(CLOUD.id, settings.choiceOf(home).connection)
        assertEquals(listOf(CLOUD), settings.connections.value)
        assertTrue(client.checked.isEmpty())
    }

    @Test
    fun `a known server needs no new agreement and keeps its key`() {
        settings = FakeAssistantSettings(CLOUD)
        val viewModel = viewModel(CLOUD.id.value)
        assertTrue(viewModel.editing.hasStoredKey)

        viewModel.change(viewModel.editing.form.copy(model = "claude-haiku", isBearer = true))
        viewModel.check()

        assertEquals(ConnectState.Saved, viewModel.state.value)
        val changed = CLOUD.copy(model = "claude-haiku", keyHeader = KeyHeader.BEARER)
        assertEquals(listOf(changed), settings.connections.value)
    }

    @Test
    fun `the stored key does not go to another server`() {
        settings = FakeAssistantSettings(CLOUD)
        val viewModel = viewModel(CLOUD.id.value)

        viewModel.change(viewModel.editing.form.copy(address = "https://api.anthropic.com:8443"))
        viewModel.check()

        assertFalse(viewModel.editing.hasStoredKey)
        assertNull(client.checked.single().key)
        assertEquals(ConnectStep.Warning("api.anthropic.com:8443"), viewModel.editing.step)
        assertEquals(listOf(CLOUD), settings.connections.value)
    }

    /** The warning on this page names only the profile that is active. */
    @Test
    fun `the agreement to another server counts only for the profile of the page`() {
        val work = ProfileId("work")
        settings = FakeAssistantSettings(CLOUD)
        listOf(home, work).forEach { settings.choose(it, AssistantChoice(CLOUD.id)) }
        val viewModel = viewModel(CLOUD.id.value)

        viewModel.change(viewModel.editing.form.copy(address = LOCAL.address))
        viewModel.check()
        assertEquals(CLOUD.id, settings.choiceOf(work).connection)
        viewModel.confirm()

        assertEquals(
            LOCAL.address,
            settings.connections.value
                .single()
                .address,
        )
        assertEquals(listOf(CLOUD.id, null), listOf(home, work).map { settings.choiceOf(it).connection })
    }

    @Test
    fun `another key replaces the stored one`() {
        settings = FakeAssistantSettings(CLOUD)
        val viewModel = viewModel(CLOUD.id.value)
        viewModel.key.setTextAndPlaceCursorAtEnd(" other ")
        viewModel.check()

        assertEquals(
            ApiKey("other"),
            settings.connections.value
                .single()
                .key,
        )
    }

    @Test
    fun `a phone that cannot write says so`() {
        settings.error = StackError.StorageFailed
        val viewModel = viewModel()
        viewModel.fill()
        viewModel.check()
        viewModel.confirm()

        assertEquals(ConnectFailure.OfPhone(StackError.StorageFailed), viewModel.editing.failure)
        assertEquals(SAMPLE_KEY, viewModel.key.text.toString())
    }

    @Test
    fun `the form comes back after Android ended the app and the key does not`() {
        viewModel().fill()

        val restored = viewModel()

        assertEquals(CLOUD.toForm(), restored.editing.form)
        assertTrue(restored.key.text.isEmpty())
        assertTrue(SAMPLE_KEY !in savedState.keys().map { savedState.get<Any>(it) }.toString())
    }

    @Test
    fun `the form is empty after the user turns the assistant off again`() =
        runTest {
            val viewModel = viewModel()
            viewModel.fill()
            viewModel.check()
            viewModel.confirm()
            assertEquals(ConnectState.Loading, viewModel.state.value)

            settings.update(home) { it.copy(connection = null) }

            assertEquals(ConnectionForm(), viewModel.editing.form)
            assertEquals(settings.connections.value.map { it.id }, viewModel.editing.offered.map { it.id })
        }

    @Test
    fun `a connection that is gone closes the page`() {
        assertEquals(ConnectState.Saved, viewModel(id = "gone").state.value)
    }

    private fun viewModel(id: String? = null) =
        ConnectViewModel(
            id = id,
            settings = settings,
            own = own,
            server = ModelServer(client, localNetwork),
            savedState = savedState,
        )

    private fun ConnectViewModel.fill(
        form: ConnectionForm = CLOUD.toForm(),
        key: String = SAMPLE_KEY,
    ) {
        change(form)
        this.key.setTextAndPlaceCursorAtEnd(key)
    }
}
