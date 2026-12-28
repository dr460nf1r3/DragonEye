package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The silences of a profile. A write gives `Forbidden` if the user has the Grafana role Viewer. */
public interface SilenceControl {
    public suspend fun silences(profile: Profile): Outcome<List<Silence>>

    /**
     * Use [RemoteControl] for this, because it counts the alerts first. The result can have another ID than the
     * [draft]: with new matchers or a new start, Alertmanager expires the old silence and creates one.
     */
    public suspend fun save(
        profile: Profile,
        draft: SilenceDraft,
    ): Outcome<SilenceId>

    /** Also succeeds if the silence is already expired. */
    public suspend fun expire(
        profile: Profile,
        id: SilenceId,
    ): Outcome<Unit>
}
