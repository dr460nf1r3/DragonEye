package org.dr460nf1r3.dragoneye.core.alerts.template

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Keeps the templates on the device, in the order of their names. They can name hosts and services, so they belong to
 * the user of the profile. Another user does not see them, and without a session there are none.
 */
public interface SilenceTemplateStore {
    public fun templates(profile: ProfileId): Flow<List<SilenceTemplate>>

    /** Changes the templates in one step, or not at all if it fails. It always fails without a session. */
    public suspend fun update(
        profile: ProfileId,
        change: (List<SilenceTemplate>) -> List<SilenceTemplate>,
    ): Outcome<Unit>
}
