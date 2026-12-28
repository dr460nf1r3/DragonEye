package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtAnnotationEntry
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeParseException

class SuppressionWithoutReason(
    config: Config,
    private val clock: Clock,
) : Rule(config, "A suppression needs a reason and an expiry date.") {
    override fun visitAnnotationEntry(annotationEntry: KtAnnotationEntry) {
        super.visitAnnotationEntry(annotationEntry)
        if (annotationEntry.shortName?.asString() in SUPPRESSIONS) {
            problemOf(annotationEntry)?.let { report(Finding(Entity.from(annotationEntry), it)) }
        }
    }

    private fun problemOf(annotationEntry: KtAnnotationEntry): String? {
        val reason =
            REASON.find(annotationEntry.lineWithLineAbove())
                ?: return "Suppression without a reason. Correct the finding, or write `$FORMAT` on the line above."
        val rawDate = reason.groupValues.last()
        val expiry = parseDate(rawDate)
        return when {
            expiry == null -> "$rawDate is not a date. Write the reason as `$FORMAT`."
            expiry < LocalDate.now(clock) -> "Suppression expired on $expiry. Correct the finding and remove it."
            else -> null
        }
    }

    private fun parseDate(text: String): LocalDate? =
        try {
            LocalDate.parse(text)
        } catch (_: DateTimeParseException) {
            null
        }

    private fun KtAnnotationEntry.lineWithLineAbove(): String {
        val before = containingFile.text.take(textRange.startOffset)
        val after = containingFile.text.drop(textRange.startOffset)
        return before.lines().takeLast(2).joinToString("\n") + after.lineSequence().first()
    }

    private companion object {
        const val FORMAT = "// reason: <text> (expires YYYY-MM-DD)"
        val REASON = Regex("""// reason: [^\s(].*\(expires (\S+)\)""")
        val SUPPRESSIONS = setOf("Suppress", "SuppressLint", "SuppressWarnings")
    }
}
