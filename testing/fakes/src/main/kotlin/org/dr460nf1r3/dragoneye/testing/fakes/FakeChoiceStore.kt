package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.ProfileId

class FakeChoiceStore : ChoiceStore {
    private val choices = mutableMapOf<ProfileId, LinkedHashMap<String, VariableSelection>>()

    override suspend fun read(
        profile: ProfileId,
        uid: String,
    ): VariableSelection? = choices[profile]?.get(uid)

    override suspend fun write(
        profile: ProfileId,
        uid: String,
        selection: VariableSelection,
    ) {
        val kept = choices.getOrPut(profile, ::LinkedHashMap)
        kept -= uid
        kept[uid] = selection
        kept.keys.take((kept.size - ChoiceStore.LIMIT).coerceAtLeast(0)).forEach(kept::remove)
    }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) {
        choices[profile]?.remove(uid)
    }

    override suspend fun deleteAll(profile: ProfileId) {
        choices -= profile
    }
}
