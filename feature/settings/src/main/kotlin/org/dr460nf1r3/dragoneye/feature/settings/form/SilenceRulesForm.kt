package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.SilenceRules

private val USUAL = SilenceRules()

@Serializable
data class SilenceRulesForm(
    val minutes: String = "${USUAL.acknowledgementMinutes}",
    val limit: String = "${USUAL.confirmationLimit}",
)

internal fun SilenceRules.toForm(): SilenceRulesForm =
    SilenceRulesForm(minutes = "$acknowledgementMinutes", limit = "$confirmationLimit")

internal fun SilenceRulesForm.problems(): Map<FormField, FormProblem> =
    listOfNotNull(
        (FormField.ACKNOWLEDGEMENT to FormProblem.NOT_MINUTES).takeIf { acceptedMinutes() == null },
        (FormField.CONFIRMATION_LIMIT to FormProblem.NOT_A_LIMIT).takeIf { acceptedLimit() == null },
    ).toMap()

/** The usual value replaces a text that has a problem, because the form also compares profiles while the user types. */
internal fun SilenceRulesForm.toRules(): SilenceRules =
    SilenceRules(
        acknowledgementMinutes = acceptedMinutes() ?: USUAL.acknowledgementMinutes,
        confirmationLimit = acceptedLimit() ?: USUAL.confirmationLimit,
    )

private fun SilenceRulesForm.acceptedMinutes(): Int? = minutes.numberIn(SilenceRules.ACKNOWLEDGEMENT_MINUTES)

private fun SilenceRulesForm.acceptedLimit(): Int? = limit.numberIn(SilenceRules.CONFIRMATION_LIMITS)

private fun String.numberIn(range: IntRange): Int? = trim().toIntOrNull()?.takeIf { it in range }
