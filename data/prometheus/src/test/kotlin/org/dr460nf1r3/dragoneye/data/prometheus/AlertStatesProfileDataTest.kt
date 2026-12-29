package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.seconds

private val NOW: Instant = Instant.parse("2026-03-10T12:00:00Z")

/** The rules have the names of the alerts that the user may see. */
class AlertStatesProfileDataTest : ProfileDataContract() {
    private val http =
        FakeAuthenticatedHttp {
            Outcome.Success(ApiResponse(200, """{"status": "success", "data": {"groups": []}}"""))
        }
    override val data =
        ProxyAlertStates(
            http = http,
            threads = ParserThreads(),
            clock = Clock.fixed(NOW, ZoneOffset.UTC),
            owners = owners,
        )

    override suspend fun write(profile: Profile) {
        data.read(profile, REQUEST)
    }

    /** The rules are in memory if the source does not ask for them. */
    override suspend fun hasData(profile: Profile): Boolean {
        val before = http.requests.size
        write(profile)
        return http.requests.size == before
    }

    private companion object {
        val REQUEST =
            AlertStateRequest(
                expressions = emptyMap(),
                range = TimeRange(start = NOW.minusSeconds(60), end = NOW),
                resolution = 15.seconds,
            )
    }
}
