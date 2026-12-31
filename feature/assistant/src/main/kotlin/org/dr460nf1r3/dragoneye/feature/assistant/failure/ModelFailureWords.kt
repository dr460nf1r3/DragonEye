package org.dr460nf1r3.dragoneye.feature.assistant.failure

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.model.visibleStart
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.assistant.R
import java.time.Duration
import java.time.temporal.ChronoUnit

@get:StringRes
internal val ModelFailure.title: Int
    get() =
        when (this) {
            ModelFailure.KeyRefused -> R.string.assistant_key_refused
            is ModelFailure.NotFound -> R.string.assistant_not_found
            is ModelFailure.LimitReached -> R.string.assistant_limit
            is ModelFailure.Refused -> R.string.assistant_refused
            ModelFailure.ConversationTooLong -> R.string.assistant_too_long
            ModelFailure.Interrupted -> R.string.assistant_interrupted
            ModelFailure.Unreachable -> R.string.assistant_unreachable
            ModelFailure.UntrustedCertificate -> R.string.assistant_certificate
            ModelFailure.Redirected -> R.string.assistant_redirected
            ModelFailure.NoTools -> R.string.assistant_no_tools
            is ModelFailure.Server -> R.string.assistant_server
            ModelFailure.Unreadable -> R.string.assistant_unreadable
        }

/** What the user can do, and then what the server says, because its words can name the real reason. */
@Composable
@ReadOnlyComposable
internal fun ModelFailure.explanation(): String {
    val said = answer
    return if (said.isNullOrBlank()) {
        advice()
    } else {
        stringResource(R.string.assistant_server_says, advice(), visibleStart(said))
    }
}

private val ModelFailure.answer: String?
    get() =
        (this as? ModelFailure.NotFound)?.message
            ?: (this as? ModelFailure.Refused)?.reason
            ?: (this as? ModelFailure.Server)?.message

@Composable
@ReadOnlyComposable
private fun ModelFailure.advice(): String {
    val wait = (this as? ModelFailure.LimitReached)?.retryAfterSeconds
    return when {
        wait != null -> {
            val duration = timeText().duration(Duration.ofSeconds(wait), ChronoUnit.SECONDS)
            stringResource(R.string.assistant_limit_wait, duration)
        }

        this is ModelFailure.Server -> {
            stringResource(hint, status)
        }

        else -> {
            stringResource(hint)
        }
    }
}

@get:StringRes
private val ModelFailure.hint: Int
    get() =
        when (this) {
            ModelFailure.KeyRefused -> R.string.assistant_key_refused_hint
            is ModelFailure.NotFound -> R.string.assistant_not_found_hint
            is ModelFailure.LimitReached -> R.string.assistant_limit_hint
            is ModelFailure.Refused -> R.string.assistant_refused_hint
            ModelFailure.ConversationTooLong -> R.string.assistant_too_long_hint
            ModelFailure.Interrupted -> R.string.assistant_interrupted_hint
            ModelFailure.Unreachable -> R.string.assistant_unreachable_hint
            ModelFailure.UntrustedCertificate -> R.string.assistant_certificate_hint
            ModelFailure.Redirected -> R.string.assistant_redirected_hint
            ModelFailure.NoTools -> R.string.assistant_no_tools_hint
            is ModelFailure.Server -> R.string.assistant_server_hint
            ModelFailure.Unreadable -> R.string.assistant_unreadable_hint
        }
