package org.dr460nf1r3.dragoneye.push.work

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.PushChoice

/** Null if the user deleted the profile or turned its notifications off while the work waited. */
internal suspend fun NotificationWork.wantedProfile(id: String?): Profile? {
    val all = profiles().profiles.first()
    return all.find { it.id.value == id }?.takeIf { store().state(it.id).first().choice != PushChoice.OFF }
}
