package org.dr460nf1r3.dragoneye.core.device.sealed

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Clock
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
internal class KeptProfileDataTest : ProfileDataContract() {
    @get:Rule
    internal val phone = SealedFilesRule()

    override val data by lazy {
        val folders = KeptFolders(File(phone.root, "kept"), phone.logger, ownerOf = owners::ownerOf)
        EncryptedKeptStore(
            folders = folders,
            files = KeptFiles(folders, phone.key(), phone.logger),
            clock = Clock.fixed(KEPT_AT, ZoneOffset.UTC),
            logger = phone.logger,
        )
    }

    override suspend fun write(profile: Profile) {
        data.write(profile, keptText("answer"))
    }

    override suspend fun hasData(profile: Profile): Boolean = data.read(profile, KEPT_TEXT, "a") != null
}
