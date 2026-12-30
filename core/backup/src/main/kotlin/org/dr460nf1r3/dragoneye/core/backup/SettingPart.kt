package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** A setting of the phone that is in a backup. */
public interface SettingPart<T : Any> {
    /** The key in the file. Another name makes the setting of each older file unknown. */
    public val name: String

    public val format: KSerializer<T>

    /** False for what the app itself would never write. Anybody can write a file. */
    public fun isValid(content: T): Boolean

    public suspend fun read(): Outcome<T>

    public suspend fun replace(content: T): Outcome<Unit>
}
