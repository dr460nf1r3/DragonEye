package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.runtime.Composable
import kotlinx.coroutines.MainScope
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.feature.settings.backup.BackupBench
import org.dr460nf1r3.dragoneye.feature.settings.offline.SavedDataViewModel
import org.dr460nf1r3.dragoneye.feature.settings.update.UpdateBench
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppearanceSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf

/** The settings with the view models of a phone without a profile. */
internal class SettingsBench(
    updates: UpdateBench = UpdateBench(),
    backup: BackupBench = BackupBench(MainScope()),
) {
    private val kept = FakeKeptStore()
    val settings =
        SettingsViewModel(
            profiles = FakeProfileStore(),
            sessions = FakeSessions(),
            appLock = FakeAppLockSettings(),
            screenLock = { true },
            unlock = FakeDeviceUnlock(),
            appearance = FakeAppearanceSettings(),
        )
    val offline =
        SavedDataViewModel(
            store = FakeOfflineStore(),
            kept = kept,
            writer = KeptWriter(kept, MainScope()),
            data = profileDataOf { emptySet() },
        )
    val updateModel = updates.viewModel()
    val create = backup.create()
    val restore = backup.restore()
}

@Composable
internal fun SettingsRouteOf(bench: SettingsBench) {
    SettingsRoute(
        onBack = {},
        onOpenProfile = {},
        onAddProfile = {},
        onOpenNotifications = {},
        content = {},
        viewModel = bench.settings,
        offline = bench.offline,
        updateModel = bench.updateModel,
        create = bench.create,
        restore = bench.restore,
    )
}
