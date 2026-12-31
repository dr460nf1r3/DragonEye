package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import mockwebserver3.MockResponse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.HttpURLConnection
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** The API behind the data source `am` of [LocalGrafana]. */
internal const val ALERTMANAGER = "/api/datasources/proxy/uid/am/api/v2"

/** An active silence with the ID `disk`. */
internal const val SILENCE =
    """
    {"id":"disk","status":{"state":"active"},"updatedAt":"2026-12-27T06:25:41Z","comment":"Disk swap","createdBy":"Kim",
    "startsAt":"2026-12-27T06:25:41Z","endsAt":"2099-12-27T06:25:41Z",
    "matchers":[{"name":"alertname","value":"DiskFull","isEqual":true,"isRegex":false}]}
    """
private val MESSAGE = hasText("Silence not ended")
private val LIST = hasContentDescription("Silences")

/** The user leaves the list before the server refuses a change, in the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class LateSilenceTest : LocalGrafanaRules() {
    @Test
    fun `a refusal after the end of the list is above the next screen`() {
        val screenLeft = CountDownLatch(1)
        grafana.answer("$ALERTMANAGER/silences") { MockResponse(body = "[$SILENCE]") }
        grafana.answer("$ALERTMANAGER/alerts") { MockResponse(body = "[]") }
        grafana.answer("$ALERTMANAGER/silence/disk") {
            screenLeft.await(1, TimeUnit.MINUTES)
            MockResponse(code = HttpURLConnection.HTTP_FORBIDDEN)
        }
        val home = grafana.profile("Home").copy(alertmanagerUid = "am")
        app.save(home)
        app.signIn(home)
        compose.onNodeWithText("Alerts").performClick()
        app.waitFor(LIST, "the alerts do not open")
        compose.onNode(LIST).performClick()
        app.waitFor(hasText("End now"), "the list has no silence")

        compose.onNodeWithText("End now").performClick()
        app.goBack()
        app.waitFor(LIST, "the list has no way back")
        compose.onNode(MESSAGE).assertDoesNotExist()
        screenLeft.countDown()

        app.waitFor(MESSAGE, "the user does not learn that the silence is still active")
        compose.onNodeWithText("Close").performClick()
        compose.onNode(MESSAGE).assertDoesNotExist()
    }
}
