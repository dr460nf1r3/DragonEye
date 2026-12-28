package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicFilesTest {
    private val http = FakeAuthenticatedHttp { Outcome.Success(ApiResponse(200, "content of ${it.path}")) }
    private val files = PublicFiles(http)
    private val profile = SAMPLE_PROFILE

    @Test
    fun `a file comes from the public folder of the Grafana of the profile`() =
        runTest {
            val text = files.text(profile, "maps/countries.geojson")

            assertEquals(Outcome.Success("content of /public/maps/countries.geojson"), text)
            assertEquals(listOf(ApiRequest(ApiRequest.Method.GET, "/public/maps/countries.geojson")), http.requests)
        }

    @Test
    fun `a file loads once for each profile`() =
        runTest {
            http.answer = {
                yield()
                Outcome.Success(ApiResponse(200, "text"))
            }

            List(3) { async { files.text(profile, "maps/countries.geojson") } }.awaitAll()
            assertEquals(1, http.requests.size)

            files.text(profile.copy(id = ProfileId("other")), "maps/countries.geojson")
            assertEquals(2, http.requests.size)
        }

    @Test
    fun `a failure is not kept`() =
        runTest {
            http.answer = { Outcome.Failure(StackError.NotFound) }
            assertEquals(Outcome.Failure(StackError.NotFound), files.text(profile, "img/icons/a.svg"))

            http.answer = { Outcome.Success(ApiResponse(200, "icon")) }
            assertEquals(Outcome.Success("icon"), files.text(profile, "img/icons/a.svg"))
        }

    /** The address is in the options of a panel, so each editor of a dashboard can write one. */
    @Test
    fun `an address outside of the public folder causes no request`() =
        runTest {
            val addresses =
                listOf(
                    "https://tiles.example.org/map.json",
                    "//tiles.example.org/map.json",
                    "/api/user",
                    "../api/user",
                    "img/../../api/user",
                    "img/%2e%2e/%2e%2e/api/user",
                    "img/icon.svg?next=https://example.org",
                    "",
                )

            addresses.forEach { assertEquals(it, Outcome.Failure(StackError.NotFound), files.text(profile, it)) }

            assertEquals(emptyList<ApiRequest>(), http.requests)
        }
}
