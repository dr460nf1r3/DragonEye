package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileStates

/**
 * Keeps the investigations on the device. They have labels of alerts and sentences of the model, so they are encrypted
 * and belong to the user of the profile. Each end of the session deletes them.
 */
public interface InvestigationStore : ProfileStates<ProfileInvestigations>
