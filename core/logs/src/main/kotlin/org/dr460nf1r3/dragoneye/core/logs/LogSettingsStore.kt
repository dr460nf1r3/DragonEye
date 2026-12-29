package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** Keeps the settings of the log screen. It never gets a log line. */
public interface LogSettingsStore {
    public val settings: Flow<LogSettings>

    /** The [change] gets the stored settings, because a screen can still show the ones from before the last choice. */
    public suspend fun update(change: (LogSettings) -> LogSettings): Outcome<Unit>
}
