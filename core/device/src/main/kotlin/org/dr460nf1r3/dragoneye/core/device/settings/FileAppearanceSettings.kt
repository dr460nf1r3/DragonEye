package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.model.then

/** Android keeps the mode for the app too, so the splash screen and the system bars have the same one. */
internal class FileAppearanceSettings(
    private val file: DataStore<Appearance>,
    private val logger: Logger,
    private val applyMode: (ThemeMode) -> Unit,
) : AppearanceSettings {
    override val appearance: Flow<Appearance> = file.data.distinctUntilChanged()

    // The answers of two writes can come back in another order, and Android must keep the mode of the last one.
    private val modes = Mutex()

    override suspend fun setMode(mode: ThemeMode): Outcome<Unit> = saveMode(mode) { it.copy(mode = mode) }

    override suspend fun setColors(colors: ThemeColors): Outcome<Unit> = save { it.copy(colors = colors) }

    suspend fun replace(appearance: Appearance): Outcome<Unit> = saveMode(appearance.mode) { appearance }

    private suspend fun saveMode(
        mode: ThemeMode,
        change: (Appearance) -> Appearance,
    ): Outcome<Unit> =
        modes.withLock {
            save(change).then {
                applyMode(mode)
                Outcome.Success(Unit)
            }
        }

    private suspend fun save(change: (Appearance) -> Appearance): Outcome<Unit> =
        file.save(logger, "settings of the appearance", change)
}
