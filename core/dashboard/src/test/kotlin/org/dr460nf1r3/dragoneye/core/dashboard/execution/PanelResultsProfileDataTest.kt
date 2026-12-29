package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.snapshotOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import java.time.Clock
import java.time.ZoneOffset
import kotlin.time.TestTimeSource

/** The phone can read the snapshot before the end and open the dashboard after it. */
internal class PanelResultsProfileDataTest : ProfileDataContract() {
    private val source = dashboard(rowOf(panel("a")), isStarred = true)
    private val resolved = ResolvedDashboard(source, variables = emptyList(), rows = source.rows)
    override val data =
        PanelResults(
            periods = DashboardPeriods(Clock.fixed(START, ZoneOffset.UTC), FakeDeviceZone(), TestTimeSource()),
            owners = owners,
        )

    override suspend fun write(profile: Profile) {
        data.remember(profile, snapshotOf(resolved))
    }

    override suspend fun hasData(profile: Profile): Boolean {
        val view = viewOf(resolved, "a")
        data.open(view.copy(profile = profile.copy(id = ProfileId("elsewhere"))))
        return data.open(view.copy(profile = profile)).results.isNotEmpty()
    }
}
