package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.model.then

/** Android keeps the mode for the app too, so the splash screen and the system bars have the same one. */
internal class FileAppearanceSettings(
    private val file: DataStore<Appearance>,
    private val logger: Logger,
    private val applyMode: (ThemeMode) -> Unit,
) : AppearanceSettings {
    override val appearance: Flow<Appearance> = file.data.distinctUntilChanged()

    override suspend fun update(change: (Appearance) -> Appearance): Outcome<Unit> =
        file.save(logger, "settings of the appearance", change).then {
            applyMode(file.data.first().mode)
            Outcome.Success(Unit)
        }
}
