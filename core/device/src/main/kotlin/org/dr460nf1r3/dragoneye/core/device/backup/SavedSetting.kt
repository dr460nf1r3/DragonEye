package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.backup.SettingPart
import org.dr460nf1r3.dragoneye.core.device.settings.read
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** A setting of a file in a backup. The [name] is the one of the file. */
internal class SavedSetting<T : Any>(
    override val name: String,
    override val format: KSerializer<T>,
    private val saved: Flow<T>,
    private val save: suspend (T) -> Outcome<Unit>,
    private val logger: Logger,
    private val accepts: (T) -> Boolean = { true },
) : SettingPart<T> {
    override fun isValid(content: T): Boolean = accepts(content)

    override suspend fun read(): Outcome<T> = saved.read(logger, "settings of the file $name")

    override suspend fun replace(content: T): Outcome<Unit> = save(content)
}
