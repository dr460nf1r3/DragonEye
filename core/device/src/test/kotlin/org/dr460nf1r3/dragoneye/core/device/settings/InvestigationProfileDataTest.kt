package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** An investigation has no address, and `ShownNotifications` asks for it before each write. */
@RunWith(RobolectricTestRunner::class)
internal class InvestigationProfileDataTest : SettingsProfileDataTest(ENDS_OF_AN_ADDRESS) {
    @get:Rule
    internal val phone = SealedFilesRule()
    override val data by lazy { FileInvestigationStore(phone.storage(), logger, digests) }

    override suspend fun write(profile: Profile) {
        data.updateState(profile.id) { it.copy(starts = listOf(KEPT_AT)) }
    }

    override suspend fun hasData(profile: Profile): Boolean =
        data
            .state(profile.id)
            .first()
            .starts
            .isNotEmpty()
}
