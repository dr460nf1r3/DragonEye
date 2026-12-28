package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Who Grafana sees behind the login of a profile. */
public interface AccountSource {
    public suspend fun account(profile: Profile): Outcome<Account>
}
