package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * The last values of the variables that the user chose, for each profile and dashboard. They belong to the owner of the
 * profile, so nobody else gets them. Without an owner nothing is read or written.
 */
public interface ChoiceStore {
    /** Null if the user chose nothing, or if the app cannot read the choice. */
    public suspend fun read(
        profile: Profile,
        uid: String,
    ): VariableSelection?

    /**
     * Drops the choice of the dashboard that was written first when a profile has more than [LIMIT] of them. Never
     * write the choice of a dashboard that [hasLineVariables].
     */
    public suspend fun write(
        profile: Profile,
        uid: String,
        selection: VariableSelection,
    )

    /** Does nothing when there is no choice. */
    public suspend fun delete(
        profile: Profile,
        uid: String,
    )

    public companion object {
        public const val LIMIT: Int = 100
    }
}
