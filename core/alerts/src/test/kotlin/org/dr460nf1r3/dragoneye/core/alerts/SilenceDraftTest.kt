package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** Alertmanager 0.35 gives HTTP 400 or 422 for each of these drafts, except for the missing comment and creator. */
class SilenceDraftTest {
    private val valid =
        SilenceDraft(
            matchers = listOf("job" equalTo "node"),
            end = NOW.plusSeconds(60),
            creator = "Dragon",
            comment = "Work",
        )

    @Test
    fun `finds the problems that the server or another operator has with a draft`() {
        val drafts =
            mapOf(
                valid to emptySet(),
                valid.copy(matchers = emptyList()) to setOf(SilenceProblem.MATCHES_EVERYTHING),
                withMatcher("job" like ".*") to setOf(SilenceProblem.MATCHES_EVERYTHING),
                withMatcher("job" like "(") to setOf(SilenceProblem.INVALID_MATCHER),
                withMatcher("" like "a") to setOf(SilenceProblem.INVALID_MATCHER),
                valid.copy(end = NOW) to setOf(SilenceProblem.ENDS_TOO_EARLY),
                valid.copy(start = NOW.plusSeconds(60)) to setOf(SilenceProblem.ENDS_TOO_EARLY),
                valid.copy(comment = " ") to setOf(SilenceProblem.NO_COMMENT),
                valid.copy(creator = "") to setOf(SilenceProblem.NO_CREATOR),
            )

        assertEquals(drafts.values.toList(), drafts.keys.map { it.problemsAt(NOW) })
    }

    @Test
    fun `one matcher with a value is enough`() {
        val draft = valid.copy(matchers = valid.matchers + ("zone" like ".*"))

        assertEquals(emptySet<SilenceProblem>(), draft.problemsAt(Instant.EPOCH))
    }

    private fun withMatcher(matcher: LabelMatcher) = valid.copy(matchers = listOf(matcher))
}
