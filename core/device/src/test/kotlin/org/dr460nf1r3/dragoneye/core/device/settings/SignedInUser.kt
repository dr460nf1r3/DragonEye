package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE

/** The user of two profiles, whom a test can change. */
internal class SignedInUser(
    home: ProfileId,
    work: ProfileId,
) {
    val name = MutableStateFlow<String?>("dragon")
    val owners =
        StoredProfileOwners(
            FakeProfileStore(SAMPLE_PROFILE.copy(id = home), SAMPLE_PROFILE.copy(id = work)),
            { name },
        )
}
