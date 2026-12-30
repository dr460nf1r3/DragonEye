package org.dr460nf1r3.dragoneye.feature.settings.backup

import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeBackups
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import java.time.Instant

internal const val PLACE = "content://files/new"

/** The parts of the phone that a backup and a restore need. The [scope] is the one of the process. */
internal class BackupBench(
    scope: CoroutineScope,
    private val profiles: FakeProfileStore = FakeProfileStore(),
) {
    val backups = FakeBackups()
    val files = FakeBackupFiles()
    val lock = FakeAppLockSettings()
    val unlock = FakeDeviceUnlock()
    val run = RestoreRun(backups, scope)
    val zone = FakeDeviceZone()

    fun create() =
        CreateBackupViewModel(
            backups = backups,
            files = files,
            profiles = profiles,
            unlock = BackupUnlock(lock, unlock),
            date = BackupDate(FakeClock(Instant.parse("2026-12-30T23:30:00Z")), zone),
        )

    fun restore() =
        RestoreViewModel(
            backups = backups,
            files = files,
            profiles = profiles,
            unlock = BackupUnlock(lock, unlock),
            run = run,
        )
}
