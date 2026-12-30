package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.serialization.KSerializer
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What a store has for one profile in a backup. The [name] is the one of the file. */
internal class SavedOfProfile<T : Any>(
    override val name: String,
    override val format: KSerializer<T>,
    private val saved: suspend (ProfileId) -> Outcome<T?>,
    private val save: suspend (ProfileId, T) -> Outcome<Unit>,
    private val accepts: (T) -> Boolean = { true },
) : ProfilePart<T> {
    override fun isValid(
        profile: Profile,
        content: T,
    ): Boolean = accepts(content)

    override suspend fun read(profile: Profile): Outcome<T?> = saved(profile.id)

    override suspend fun add(
        profile: Profile,
        content: T,
    ): Outcome<Unit> = save(profile.id, content)
}
