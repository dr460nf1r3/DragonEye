package org.dr460nf1r3.dragoneye.offline

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.core.model.toProblem
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes

private val LONGEST_RUN = 2.minutes

/** One refresh of a profile without a screen. */
internal class OfflineRefresh
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val owners: ProfileOwners,
        private val store: OfflineStore,
        private val sources: OfflineSources,
        private val writer: KeptWriter,
        private val clock: Clock,
    ) {
        /** Asks nothing for a profile that was deleted or needs a login while the work waited. */
        suspend fun run(id: ProfileId) {
            val profile = profiles.profiles.first().find { it.id == id }
            val owner = profile?.let { owners.ownerOf(it) }
            if (owner != null && store.enabled.first()) refresh(profile, owner)
        }

        private suspend fun refresh(
            profile: Profile,
            owner: String,
        ) {
            var dashboards = 0
            val end =
                withTimeoutOrNull(LONGEST_RUN) { sources.read(profile, onDashboard = { dashboards++ }).toEnd() }
                    ?: RefreshRun.End.TIME_LIMIT
            writer.flush()
            store.note(profile, owner) { it.copy(lastRun = RefreshRun(clock.instant(), end, dashboards)) }
        }
    }

internal fun StackError?.toEnd(): RefreshRun.End =
    when (this?.toProblem()) {
        null -> RefreshRun.End.COMPLETE
        ReadProblem.SIGNED_OUT -> RefreshRun.End.SIGNED_OUT
        ReadProblem.UNREACHABLE -> RefreshRun.End.UNREACHABLE
        ReadProblem.GONE, ReadProblem.CONFIDENTIAL, ReadProblem.UNSUPPORTED, ReadProblem.FAILED -> RefreshRun.End.FAILED
    }
