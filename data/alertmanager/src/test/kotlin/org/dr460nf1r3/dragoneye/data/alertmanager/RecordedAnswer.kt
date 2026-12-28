package org.dr460nf1r3.dragoneye.data.alertmanager

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE

internal val PROFILE = SAMPLE_PROFILE.copy(alertmanagerUid = "alert manager")

/** The path of the API behind the data source of [PROFILE]. */
internal const val API = "/api/datasources/proxy/uid/alert%20manager/api/v2"

/**
 * Reads an answer that Alertmanager 0.35.1 of the test stack gave through Grafana.
 *
 * To record the answers again, start `nix run .#stack`, post two alerts with the name `Recorded` and the instances `a`
 * and `b` to `http://127.0.0.1:9093/api/v2/alerts`, and silence instance `a`. Then save the answers of
 * `curl --user local:dragon:eye http://127.0.0.1:3000/api/datasources/proxy/uid/alertmanager/api/v2/<path>` in
 * `src/test/resources`. The paths are `alerts`, `alerts/groups` (`groups.json`), `silences`, `receivers` and `status`.
 * Remove the silences of other tests, and shorten `config.original` of the status.
 */
internal fun recorded(name: String): String =
    checkNotNull(PROFILE::class.java.getResource("/$name.json")) { "There is no answer $name" }.readText()

internal fun answering(
    body: String,
    status: Int = 200,
) = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(status, body)) }
