package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAuthenticatedHttp
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ProxySilenceControlTest {
    private val id = SilenceId("b7f4cec9-512e-4afc-b421-76eb0ef976b1")
    private val operations =
        mapOf(
            Operation.EQUALS to """"isRegex":false,"isEqual":true""",
            Operation.NOT_EQUALS to """"isRegex":false,"isEqual":false""",
            Operation.MATCHES to """"isRegex":true,"isEqual":true""",
            Operation.NOT_MATCHES to """"isRegex":true,"isEqual":false""",
        )
    private val matchers = operations.keys.map { LabelMatcher(name = "job", value = "a", operation = it) }
    private val matcherTexts = operations.values.joinToString(",") { """{"name":"job","value":"a",$it}""" }
    private val draft =
        SilenceDraft(
            matchers = matchers,
            end = Instant.parse("2026-12-27T06:30:00Z"),
            creator = "Dragon",
            comment = "Work",
        )

    @Test
    fun `reads a silence`() =
        runTest {
            val http = answering(recorded("silences"))

            val silences = ProxySilenceControl(http, ParserThreads()).silences(PROFILE)

            val expected =
                Silence(
                    id = id,
                    matchers =
                        listOf("alertname" to "Recorded", "instance" to "a").map { (name, value) ->
                            LabelMatcher(name = name, value = value)
                        },
                    start = Instant.parse("2026-12-27T06:25:39.785Z"),
                    end = Instant.parse("2026-12-27T06:55:39.772Z"),
                    creator = "Dragon Admin",
                    comment = "ACK! x",
                    annotations = mapOf("ticket" to "T-1"),
                    state = SilenceState.ACTIVE,
                )
            assertEquals(Outcome.Success(listOf(expected)), silences)
            assertEquals(ApiRequest(Method.GET, "$API/silences"), http.requests.single())
        }

    @Test
    fun `reads each state and each kind of matcher`() =
        runTest {
            val silences =
                listOf("pending", "active", "expired").map { state ->
                    val text = recorded("silences").replace(oldValue = """"active"""", newValue = """"$state"""")
                    text.replace(Regex(""""matchers": \[[^\]]*\]"""), """"matchers": [$matcherTexts]""")
                }

            val found =
                silences.map {
                    ProxySilenceControl(answering(it), ParserThreads()).silences(PROFILE).expectSuccess().single()
                }

            assertEquals(SilenceState.entries, found.map { it.state })
            assertEquals(matchers, found.first().matchers)
        }

    /** Alertmanager moves a start in the past to its own time. A clock of the phone that is fast has no effect then. */
    @Test
    fun `a new silence starts now for the server`() =
        runTest {
            val http = answering("""{"silenceID": "new"}""")

            assertEquals(
                Outcome.Success(SilenceId("new")),
                ProxySilenceControl(http, ParserThreads()).save(PROFILE, draft),
            )

            val body =
                """{"matchers":[$matcherTexts],"startsAt":"1970-01-01T00:00:00Z","endsAt":"2026-12-27T06:30:00Z",""" +
                    """"createdBy":"Dragon","comment":"Work","annotations":{}}"""
            val request = http.requests.single()
            assertEquals(ApiRequest(Method.POST, "$API/silences"), request.copy(body = null))
            assertEquals(Json.parseToJsonElement(body), Json.parseToJsonElement(request.json()))
        }

    @Test
    fun `a changed silence keeps its ID, its start and the annotations of other tools`() =
        runTest {
            val http = answering("""{"silenceID": "a"}""")
            val start = Instant.parse("2026-12-27T06:00:00Z")

            ProxySilenceControl(http, ParserThreads())
                .save(PROFILE, draft.copy(id = id, start = start, annotations = mapOf("ticket" to "T-1")))

            val sent = Json.parseToJsonElement(http.requests.single().json()).toString()
            listOf(""""id":"${id.value}"""", """"startsAt":"$start"""", """"annotations":{"ticket":"T-1"}""")
                .forEach { assertEquals(sent, true, it in sent) }
        }

    @Test
    fun `gives the reason of Alertmanager and of Grafana`() =
        runTest {
            val reasons =
                mapOf(
                    """"end time can't be in the past"""" to "end time can't be in the past",
                    """{"message": "bad request data"}""" to "bad request data",
                    "<html>" to null,
                    "[]" to null,
                )

            val errors =
                reasons.keys.map {
                    ProxySilenceControl(answering(it, status = 400), ParserThreads()).save(PROFILE, draft)
                }

            assertEquals(reasons.values.map { Outcome.Failure(StackError.Server(400, it)) }, errors)
        }

    @Test
    fun `expires a silence`() =
        runTest {
            val http = answering("")

            assertEquals(Outcome.Success(Unit), ProxySilenceControl(http, ParserThreads()).expire(PROFILE, id))

            assertEquals(ApiRequest(Method.DELETE, "$API/silence/${id.value}"), http.requests.single())
        }

    @Test
    fun `a Viewer gets a typed error`() =
        runTest {
            val refusal = Outcome.Failure(StackError.Forbidden("plugin proxy route access denied"))
            val control = ProxySilenceControl(FakeAuthenticatedHttp { refusal }, ParserThreads())

            assertEquals(refusal, control.save(PROFILE, draft))
            assertEquals(refusal, control.expire(PROFILE, id))
        }

    /** Alertmanager has the silence, so a second attempt would make a second one. */
    @Test
    fun `an unreadable answer to a new silence counts as a lost one`() =
        runTest {
            val control = ProxySilenceControl(answering("<html>"), ParserThreads())

            assertEquals(Outcome.Failure(StackError.AnswerLost), control.save(PROFILE, draft))
        }

    private fun ApiRequest.json() = (checkNotNull(body) as RequestContent.Json).text
}
