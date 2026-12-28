package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The last values of the variables that the user chose, for each profile and dashboard. */
public interface ChoiceStore {
    /** Null if the user chose nothing, or if the app cannot read the choice. */
    public suspend fun read(
        profile: ProfileId,
        uid: String,
    ): VariableSelection?

    /**
     * Drops the choice of the dashboard that was written first when a profile has more than [LIMIT] of them. Never
     * write the choice of a dashboard that [hasLineVariables].
     */
    public suspend fun write(
        profile: ProfileId,
        uid: String,
        selection: VariableSelection,
    )

    /** Does nothing when there is no choice. */
    public suspend fun delete(
        profile: ProfileId,
        uid: String,
    )

    /**
     * Call it when the profile is deleted, when its user signs out and when it gets another Grafana, because a value
     * can be the name of a host. It never throws, so it cannot stop a sign-out.
     */
    public suspend fun deleteAll(profile: ProfileId)

    public companion object {
        public const val LIMIT: Int = 100
    }
}
