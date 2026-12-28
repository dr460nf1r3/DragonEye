package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** After a change of the address, the store only has what the user types at the new one. */
@RunWith(RobolectricTestRunner::class)
internal class QueryLogProfileDataTest : SettingsProfileDataTest(ProfileEnd.entries.toSet() - ProfileEnd.MOVED) {
    private val storage by lazy {
        EncryptedStorage(
            directory = File(folder.root, "sealed"),
            key = KeySetFile(File(folder.root, "keys"), MemoryMasterKey(), logger),
            scope = CoroutineScope(Job()),
            logger = logger,
        )
    }
    override val data by lazy { FileQueryLogStore(storage, logger, digests) }

    override suspend fun write(profile: Profile) {
        data.update(profile.id) { it.withSaved("Up", ConsoleQuery("up")) }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.log(profile.id).first() != QueryLog()
}
