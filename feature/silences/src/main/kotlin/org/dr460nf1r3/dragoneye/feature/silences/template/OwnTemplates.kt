package org.dr460nf1r3.dragoneye.feature.silences.template

import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The [profile] is null as soon as the screen belongs to another owner. This is an error as after a sign-out. */
internal suspend fun SilenceTemplateStore.updateFor(
    profile: Profile?,
    change: (List<SilenceTemplate>) -> List<SilenceTemplate>,
): Outcome<Unit> = profile?.let { update(it.id, change) } ?: Outcome.Failure(StackError.SignedOut)
