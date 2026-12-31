package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NotificationValues
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.assistant.R
import java.time.format.TextStyle

@Composable
@ReadOnlyComposable
internal fun changedNotifications(
    before: NotificationValues,
    after: NotificationValues,
): List<SuggestedValue> {
    val old = before.lines()
    return after.lines().mapIndexed { index, value ->
        val was = old[index].run { if (matchers.isEmpty()) text else matchers.line() }
        value.copy(before = was.takeIf { value.copy(before = null) != old[index] })
    }
}

@Composable
@ReadOnlyComposable
private fun NotificationValues.lines(): List<SuggestedValue> {
    val all = stringResource(R.string.assistant_chat_value_all)
    val names = receivers.sorted().joinToString(transform = ::wholeName)
    val start =
        listOf(
            value(R.string.assistant_chat_value_receivers, names.ifEmpty { all }),
            value(R.string.assistant_chat_value_matchers, all).copy(matchers = matchers),
        )
    val rules =
        AlertSeverity.entries.map { severity ->
            value(severity.title, severities[severity]?.text().orEmpty())
        }
    return start + rules + value(R.string.assistant_chat_value_quiet, quietText())
}

@Composable
@ReadOnlyComposable
private fun NotificationValues.quietText(): String {
    val hours = quietHours ?: return stringResource(R.string.assistant_chat_value_none)
    val time = timeText()
    val locale = LocalResources.current.configuration.locales[0]
    val days = hours.days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
    return stringResource(
        R.string.assistant_chat_value_quiet_text,
        time.clock(hours.start),
        time.clock(hours.end),
        days,
    )
}

@Composable
@ReadOnlyComposable
private fun SeverityRule.text(): String =
    if (usual == quiet) {
        stringResource(usual.title)
    } else {
        stringResource(R.string.assistant_chat_value_rule, stringResource(usual.title), stringResource(quiet.title))
    }

@get:StringRes
private val Delivery.title: Int
    get() =
        when (this) {
            Delivery.NONE -> R.string.assistant_chat_value_hidden
            Delivery.SILENT -> R.string.assistant_chat_value_silent
            Delivery.SOUND -> R.string.assistant_chat_value_sound
        }

@get:StringRes
private val AlertSeverity.title: Int
    get() =
        when (this) {
            AlertSeverity.CRITICAL -> R.string.assistant_chat_value_critical
            AlertSeverity.WARNING -> R.string.assistant_chat_value_warning
            AlertSeverity.INFO -> R.string.assistant_chat_value_info
            AlertSeverity.OTHER -> R.string.assistant_chat_value_other
        }
