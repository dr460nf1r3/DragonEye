package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What each [SilenceTemplateStore] does. The entries of the tests are the names of the templates. */
abstract class SilenceTemplateStoreContract : OwnedStoreContract() {
    protected abstract val store: SilenceTemplateStore

    override fun entries(profile: ProfileId): Flow<List<String>> =
        store.templates(profile).map { all -> all.map { it.name } }

    override suspend fun add(
        profile: ProfileId,
        entry: String,
    ): Outcome<Unit> = store.update(profile) { it.with(template(entry)) }

    protected fun template(name: String): SilenceTemplate =
        SilenceTemplate(
            name = name,
            matchers = listOf(LabelMatcher(name = "instance", value = "web-1")),
            minutes = 30,
            comment = "Reboot",
        )
}
