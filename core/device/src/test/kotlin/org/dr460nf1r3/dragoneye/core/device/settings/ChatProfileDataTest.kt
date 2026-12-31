package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.device.sealed.OwnedFolders
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A chat has no address, so this leaves out `MOVED`. The engine asks `OwnProfile` before each write, which ends with
 * the address.
 */
@RunWith(RobolectricTestRunner::class)
internal class ChatProfileDataTest :
    ProfileDataContract(setOf(ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED)) {
    @get:Rule
    internal val phone = SealedFilesRule()

    override val data by lazy {
        FileChatStore(
            folders = OwnedFolders(phone.root, phone.logger),
            key = phone.key(),
            owners = StoredProfileOwners(profiles, sessions::loginNames),
            clock = FakeClock(KEPT_AT),
            logger = phone.logger,
        )
    }

    override suspend fun write(profile: Profile) {
        data.save(sampleChat(profile = profile.id))
    }

    override suspend fun hasData(profile: Profile): Boolean = data.chats(profile.id).first().isNotEmpty()
}
