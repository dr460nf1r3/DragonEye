package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.backup.Backup
import java.time.Instant

data class SampleBackup(
    override val createdAt: Instant = Instant.parse("2026-12-30T12:00:00Z"),
    override val appVersion: String = "0.3.0",
    override val profiles: List<Backup.Entry> =
        listOf(
            Backup.Entry(name = "Homelab", hasLogin = true),
            Backup.Entry(name = "Work", hasLogin = true),
            Backup.Entry(name = "Club", hasLogin = false),
        ),
) : Backup
