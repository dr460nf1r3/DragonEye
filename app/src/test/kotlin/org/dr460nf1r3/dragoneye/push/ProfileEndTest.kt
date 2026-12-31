package org.dr460nf1r3.dragoneye.push

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormViewModel
import org.dr460nf1r3.dragoneye.feature.settings.form.SaveChecks
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileViewModel
import org.dr460nf1r3.dragoneye.feature.settings.relay.RelaySetup
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayTokens
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStorageKey
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Each way in the settings that ends a login also ends the registration at the relay. The real application would start
 * its work.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ProfileEndTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    @Test
    fun `a deleted profile leaves the relay`() =
        endsWith { bench ->
            profileOf(bench).delete()
            advanceUntilIdle()
            assertEquals(emptyList<Profile>(), bench.profiles.profiles.first())
        }

    @Test
    fun `a profile that signs out leaves the relay`() = endsWith { bench -> profileOf(bench).signOut() }

    @Test
    fun `a profile with another login leaves the old relay`() =
        endsWith { bench ->
            val form = formOf(bench)
            val old = (form.state.value as ProfileFormState.Editing).form
            form.change(old.copy(oidc = old.oidc.copy(clientId = "another"), relayUrl = "https://new.example.org"))
            form.save()
        }

    private fun endsWith(action: suspend TestScope.(PushBench) -> Unit) =
        runTest {
            val bench = PushBench(backgroundScope)
            bench.registrar.sync()
            val device = bench.device()

            action(bench)
            advanceUntilIdle()

            assertEquals(listOf(device), bench.relay.removed)
        }

    private fun profileOf(bench: PushBench) =
        ProfileViewModel(
            id = HOME.id.value,
            profiles = bench.profiles,
            sessions = bench.sessions,
            catalog = FakeDashboardCatalog(),
            storageKey = FakeStorageKey(),
        )

    private fun formOf(bench: PushBench) =
        ProfileFormViewModel(
            id = HOME.id.value,
            profiles = bench.profiles,
            sessions = bench.sessions,
            relay =
                RelaySetup(
                    tokens = FakeRelayTokens(),
                    accounts = FakeRelayAccountSource { error("The new relay has no token") },
                    history = FakeAlertHistory { error("The new relay has no token") },
                ),
            checks = SaveChecks(FakeLocalNetworkAccess(), FakeAppLockSettings(), FakeDeviceUnlock()),
            savedState = SavedStateHandle(),
        )
}
