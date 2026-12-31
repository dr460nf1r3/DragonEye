package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.junit.Rule
import org.junit.rules.TemporaryFolder

/** The ends of a store whose data stays readable for the user of the same address. */
internal val ENDS_OF_AN_ADDRESS = ProfileEnd.entries.toSet() - ProfileEnd.MOVED

/** A store in a file with the settings. */
internal abstract class SettingsProfileDataTest(
    ends: Set<ProfileEnd> = ProfileEnd.entries.toSet(),
) : ProfileDataContract(ends) {
    @get:Rule
    val folder = TemporaryFolder()
    internal val logger = FakeLogger()
    internal val files by lazy { SettingsFiles(folder.root, CoroutineScope(Job()), logger) }
    internal val digests by lazy { StoredProfileOwners(profiles, sessions::loginNames) }
}
