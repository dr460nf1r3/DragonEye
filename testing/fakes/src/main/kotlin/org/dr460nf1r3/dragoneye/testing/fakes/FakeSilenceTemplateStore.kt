package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Its only user always has a session. */
class FakeSilenceTemplateStore : SilenceTemplateStore {
    var error: StackError? = null
    private val templates = MutableStateFlow(emptyMap<ProfileId, List<SilenceTemplate>>())

    override fun templates(profile: ProfileId): Flow<List<SilenceTemplate>> = templates.map { it[profile].orEmpty() }

    override suspend fun update(
        profile: ProfileId,
        change: (List<SilenceTemplate>) -> List<SilenceTemplate>,
    ): Outcome<Unit> = error.orElse { templates.update { it + (profile to change(it[profile].orEmpty())) } }
}
