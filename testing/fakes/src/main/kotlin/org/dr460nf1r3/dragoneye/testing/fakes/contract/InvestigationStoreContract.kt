package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import java.time.Instant

/** What each [InvestigationStore] does. The entries of the tests are the keys of the groups. */
abstract class InvestigationStoreContract : OwnedStoreContract() {
    protected abstract val store: InvestigationStore

    override fun entries(profile: ProfileId): Flow<List<String>> =
        store.state(profile).map { state -> state.groups.keys.map { it.value } }

    override suspend fun add(
        profile: ProfileId,
        entry: String,
    ): Outcome<Unit> =
        store.updateState(profile) { it.copy(groups = it.groups + (NotificationKey(entry) to INVESTIGATION)) }

    protected companion object {
        val INVESTIGATION: Investigation =
            Investigation(
                alerts =
                    listOf(
                        Alert(
                            fingerprint = Fingerprint("disk"),
                            labels = mapOf("alertname" to "DiskFull", "instance" to "web-1"),
                            annotations = emptyMap(),
                            state = AlertState.ACTIVE,
                            receivers = listOf("default"),
                            startedAt = Instant.EPOCH,
                            silencedBy = emptyList(),
                            generatorUrl = null,
                        ),
                    ),
                queuedAt = Instant.EPOCH,
                state =
                    InvestigationState.Judged(Verdict(Verdict.Advice.STEP_IN, "The disk is full."), at = Instant.EPOCH),
                chat = "chat",
            )
    }
}
