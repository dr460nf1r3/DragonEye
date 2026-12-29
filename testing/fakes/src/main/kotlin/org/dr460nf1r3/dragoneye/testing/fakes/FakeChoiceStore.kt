package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ownerOf

/** As on the phone, only the user who made a choice gets it. */
class FakeChoiceStore(
    private val owners: ProfileOwners = FakeProfileOwners(),
) : ChoiceStore {
    private val choices = mutableMapOf<ProfileId, OfUser>()

    override suspend fun read(
        profile: Profile,
        uid: String,
    ): VariableSelection? = ofUser(profile)?.run { dashboards[uid] }

    override suspend fun write(
        profile: Profile,
        uid: String,
        selection: VariableSelection,
    ) {
        val user = owners.ownerOf(profile) ?: return
        val kept = (ofUser(profile) ?: OfUser(user).also { choices[profile.id] = it }).dashboards
        kept -= uid
        kept[uid] = selection
        kept.keys.take((kept.size - ChoiceStore.LIMIT).coerceAtLeast(0)).forEach(kept::remove)
    }

    override suspend fun delete(
        profile: Profile,
        uid: String,
    ) {
        ofUser(profile)?.run { dashboards.remove(uid) }
    }

    private suspend fun ofUser(profile: Profile): OfUser? {
        val user = owners.ownerOf(profile)
        return choices[profile.id]?.takeIf { it.user == user }
    }

    private data class OfUser(
        val user: String,
        val dashboards: MutableMap<String, VariableSelection> = LinkedHashMap(),
    )
}
