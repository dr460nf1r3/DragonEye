package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression

class WallClockAccess(
    config: Config,
) : Rule(config, "Code that reads the wall clock has no repeatable test.") {
    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val call = expression.selectorExpression as? KtCallExpression
        val receiver = expression.receiverExpression.text
        if (call != null && call.valueArguments.isEmpty() && call.readsClockOf(receiver)) {
            report(Finding(Entity.from(expression), "${expression.text} reads the wall clock. Inject a Clock instead."))
        }
    }

    private fun KtCallExpression.readsClockOf(receiver: String): Boolean =
        when (calleeExpression?.text) {
            "now" -> receiver.endsWith("Clock.System") || receiver.substringAfterLast('.') in TIME_TYPES
            "currentTimeMillis" -> receiver.substringAfterLast('.') == "System"
            else -> false
        }

    private companion object {
        val TIME_TYPES =
            setOf(
                "Instant",
                "LocalDate",
                "LocalDateTime",
                "LocalTime",
                "OffsetDateTime",
                "ZonedDateTime",
            )
    }
}
