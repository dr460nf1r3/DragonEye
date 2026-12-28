package org.dr460nf1r3.dragoneye.feature.settings.update

import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateCheck
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.choose
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeReleaseSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeUpdateDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeUpdateSettings
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

internal val INSTALLED = ReleaseVersion(major = 1, minor = 2, patch = 0)
internal val NEWER = Release(ReleaseVersion(major = 1, minor = 4, patch = 1), changes = "- New")
internal val NOW: Instant = Instant.parse("2026-12-27T14:30:00Z")

internal class UpdateBench {
    val settings = FakeUpdateSettings()
    val source = FakeReleaseSource(NEWER)
    val surfaces = FakeSurfaceStore()
    private val installed = InstalledApp(INSTALLED, flavor = "full") { "### Features\n\n- Old" }

    fun turnOn() {
        settings.state.value = UpdateState(known = INSTALLED).choose(isOn = true)
    }

    fun viewModel(profiles: FakeProfileStore = FakeProfileStore()) =
        UpdateViewModel(
            settings = settings,
            updateCheck =
                UpdateCheck(
                    source = source,
                    settings = settings,
                    display = FakeUpdateDisplay(),
                    installed = INSTALLED,
                    clock = Clock.fixed(NOW, ZoneOffset.UTC),
                ),
            source = source,
            installed = installed,
            profiles = profiles,
            surfaces = surfaces,
        )
}
