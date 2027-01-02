package org.dr460nf1r3.dragoneye.push.notifications

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.notify.InvestigationProblem
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.Verdict
import org.dr460nf1r3.dragoneye.core.notify.Verdict.Advice

/** Keeps the style of each line, which a text of the model never has. Without a line it is an empty text. */
internal fun linesOf(vararg lines: CharSequence?): CharSequence =
    lines.filterNot(CharSequence?::isNullOrEmpty).foldIndexed(SpannableStringBuilder()) { index, text, line ->
        if (index > 0) text.append('\n')
        text.append(line)
    }

/** The [text] of the alerts together with what the assistant knows. */
internal fun Context.linesOf(
    text: String,
    state: InvestigationState?,
): CharSequence =
    when (state) {
        null, InvestigationState.Waiting -> {
            text
        }

        is InvestigationState.Running -> {
            linesOf(text, getString(R.string.notifications_investigating))
        }

        is InvestigationState.Judged -> {
            linesOf(lineOf(state.verdict), text)
        }

        is InvestigationState.Failed -> {
            linesOf(text, getString(R.string.notifications_not_investigated, getString(state.problem.text)))
        }
    }

/** For the lock screen. It has no reason, because that can have a name or a part of a log line. */
internal fun Context.publicTextOf(
    counts: String,
    state: InvestigationState?,
): String {
    if (state !is InvestigationState.Judged) return counts
    return getString(R.string.notifications_public_verdict, counts, getString(state.verdict.advice.title))
}

private fun Context.lineOf(verdict: Verdict): CharSequence {
    val line = SpannableStringBuilder(getString(R.string.notifications_verdict, getString(verdict.advice.title)))
    line.setSpan(StyleSpan(Typeface.BOLD), 0, line.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    val unclear = R.string.notifications_no_answer.takeIf { verdict.advice == Advice.NOT_CLEAR }
    val reason = verdict.reason ?: unclear?.let(::getString) ?: return line
    return line.append(' ').append(reason)
}

@get:StringRes
private val Advice.title: Int
    get() =
        when (this) {
            Advice.STEP_IN -> R.string.notifications_step_in
            Advice.CAN_BE_SILENCED -> R.string.notifications_can_be_silenced
            Advice.NOT_CLEAR -> R.string.notifications_not_clear
        }

@get:StringRes
private val InvestigationProblem.text: Int
    get() =
        when (this) {
            InvestigationProblem.UNREACHABLE -> R.string.notifications_model_unreachable
            InvestigationProblem.KEY_REFUSED -> R.string.notifications_model_key_refused
            InvestigationProblem.LIMIT_REACHED -> R.string.notifications_model_limit
            InvestigationProblem.REFUSED -> R.string.notifications_model_refused
            InvestigationProblem.TOOK_TOO_LONG -> R.string.notifications_model_too_long
            InvestigationProblem.TURNED_OFF -> R.string.notifications_model_off
            InvestigationProblem.SERVER_FAILED -> R.string.notifications_model_failed
        }
