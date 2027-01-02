package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile

/** One attempt to get a verdict for an alert group. It writes each state into the store and into the notification. */
public interface InvestigationRun {
    /**
     * If the caller cancels it, the state is [InvestigationState.Waiting] again. After a [last attempt][isLastAttempt]
     * the result is never [InvestigationEnd.Again].
     */
    public suspend fun investigate(
        profile: Profile,
        group: NotificationKey,
        isLastAttempt: Boolean,
    ): InvestigationEnd
}
