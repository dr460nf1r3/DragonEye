package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.StorageKey
import org.dr460nf1r3.dragoneye.core.device.settings.outcomeOf
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The [key] for the user, who can replace it when it is lost. */
internal class KeySetStorageKey(
    private val key: KeySetFile,
    private val logger: Logger,
    private val disk: CoroutineDispatcher,
) : StorageKey {
    override val missing: Flow<Boolean> = key.missing

    override suspend fun replaceMissing(): Outcome<Unit> =
        withContext(disk) { outcomeOf(logger, "new keys of the encrypted files") { key.replaceMissing() } }
}
