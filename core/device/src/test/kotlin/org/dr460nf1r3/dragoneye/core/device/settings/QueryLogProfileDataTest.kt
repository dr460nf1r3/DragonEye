package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withSaved

/** After a change of the address, the store only has what the user types at the new one. */
internal class QueryLogProfileDataTest : SettingsProfileDataTest(ProfileEnd.entries.toSet() - ProfileEnd.MOVED) {
    override val data by lazy { FileQueryLogStore(files.queries(), digests, logger) }

    override suspend fun write(profile: Profile) {
        data.update(profile.id) { it.withSaved("Up", ConsoleQuery("up")) }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.log(profile.id).first() != QueryLog()
}
