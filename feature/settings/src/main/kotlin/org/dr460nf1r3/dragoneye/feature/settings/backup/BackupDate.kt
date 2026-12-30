package org.dr460nf1r3.dragoneye.feature.settings.backup

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** The day on the phone, for the name of a file. */
class BackupDate
    @Inject
    constructor(
        private val clock: Clock,
        private val zone: DeviceZone,
    ) {
        fun today(): LocalDate = clock.instant().atZone(zone.current()).toLocalDate()
    }
