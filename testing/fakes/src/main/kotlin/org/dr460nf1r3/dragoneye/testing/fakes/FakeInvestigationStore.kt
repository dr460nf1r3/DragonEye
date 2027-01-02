package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.ProfileInvestigations

class FakeInvestigationStore(
    profiles: ProfileStore? = null,
) : FakeProfileStates<ProfileInvestigations>(ProfileInvestigations(), profiles),
    InvestigationStore
