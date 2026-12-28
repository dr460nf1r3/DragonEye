package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Keeps the settings of the log screen. It never gets a log line. */
public interface LogSettingsStore {
    public val settings: Flow<LogSettings>

    public suspend fun save(settings: LogSettings): Outcome<Unit>
}
