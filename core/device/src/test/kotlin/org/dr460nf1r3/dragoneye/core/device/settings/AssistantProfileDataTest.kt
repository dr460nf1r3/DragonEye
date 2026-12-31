package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The choice comes from the user and not from the stack, so it can also change without a session.
 * `FileAssistantSettingsTest` has what the other ends do.
 */
@RunWith(RobolectricTestRunner::class)
internal class AssistantProfileDataTest : ProfileDataContract(setOf(ProfileEnd.DELETED)) {
    @get:Rule
    internal val phone = SealedFilesRule()

    override val data by lazy {
        FileAssistantSettings(
            storage = phone.storage(),
            profiles = profiles,
            pending = flowOf(emptySet()),
            logger = phone.logger,
        )
    }

    override suspend fun write(profile: Profile) {
        data.update(profile.id) { it.copy(prompt = "Be short.") }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.choice(profile.id).first() != AssistantChoice()
}
