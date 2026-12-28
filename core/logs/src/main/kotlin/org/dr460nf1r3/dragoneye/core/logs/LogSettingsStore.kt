package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Keeps the settings of the log screen. It never gets a log line. */
public interface LogSettingsStore {
    public val settings: Flow<LogSettings>

    /** Changes what is stored and not what a screen shows, because a second fast choice comes before the first one is shown. */
    public suspend fun update(change: (LogSettings) -> LogSettings): Outcome<Unit>
}
