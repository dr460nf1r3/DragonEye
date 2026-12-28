package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class SuppressionWithoutReasonTest {
    private val today = Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC)
    private val rule = SuppressionWithoutReason(Config.empty, today)

    @Test
    fun `finds a suppression without a reason and a date`() {
        rule.assertFinds(
            suppressionBelow(""),
            suppressionBelow("// The API returns five rows."),
            suppressionBelow("// reason: the API returns five rows"),
            suppressionBelow("// reason: (expires 2027-01-31)"),
            """@file:Suppress("MagicNumber")""",
            """@SuppressLint("NewApi") fun limit() = 5""",
            correction = "// reason: <text> (expires YYYY-MM-DD)",
        )
    }

    @Test
    fun `finds a suppression with an impossible date`() {
        rule.assertFinds(
            suppressionBelow("// reason: the API returns five rows (expires 2027-02-31)"),
            correction = "2027-02-31 is not a date",
        )
    }

    @Test
    fun `finds a suppression that is expired`() {
        rule.assertFinds(
            suppressionBelow("// reason: the API returns five rows (expires 2026-12-25)"),
            correction = "expired on 2026-12-25",
        )
    }

    @Test
    fun `accepts a suppression with a reason until its last day`() {
        rule.assertAccepts(
            suppressionBelow("// reason: the API returns five rows (expires 2026-12-26)"),
            """
            @Suppress("MagicNumber") // reason: the API returns five rows (expires 2026-12-26)
            fun limit() = 5
            """.trimIndent(),
            """@Deprecated("Use rows") fun limit() = 5""",
        )
    }

    private fun suppressionBelow(comment: String) =
        """
        $comment
        @Suppress("MagicNumber")
        fun limit() = 5
        """.trimIndent()
}
