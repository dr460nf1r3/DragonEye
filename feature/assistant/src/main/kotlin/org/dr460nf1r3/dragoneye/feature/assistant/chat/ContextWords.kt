package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.status.shownAlertName
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** The chip for what the screen shows. Null if it has nothing for the model. */
@Composable
@ReadOnlyComposable
internal fun ScreenContext.chipText(): PillText? {
    val name = kindName ?: return null
    val value =
        when (this) {
            ScreenContext.Nothing -> ""
            is ScreenContext.Alerts -> activeText(active)
            is ScreenContext.OneAlert -> visibleName(shownAlertName(alert.name))
            is ScreenContext.Investigated -> nameOfAlerts(alerts.commonName, alerts.size)
            is ScreenContext.OneDashboard -> visibleName(title)
            is ScreenContext.Panel -> visibleName(title)
            is ScreenContext.Query -> visibleQuery(query.expression)
            is ScreenContext.Logs -> visibleQuery(expression)
            is ScreenContext.Silences -> activeText(active)
        }
    return PillText(value = value, name = stringResource(name))
}

@Composable
@ReadOnlyComposable
private fun activeText(count: Int): String =
    pluralStringResource(id = R.plurals.assistant_chat_context_active, count = count, count)

/** Null if the alerts have different names. */
internal val List<Alert>.commonName: String?
    get() = map(Alert::name).distinct().singleOrNull()

/** The name that all of the alerts have, or their number. */
@Composable
@ReadOnlyComposable
internal fun nameOfAlerts(
    commonName: String?,
    count: Int,
): String =
    if (commonName == null) {
        pluralStringResource(id = R.plurals.assistant_chat_size_alerts, count = count, count)
    } else {
        visibleName(shownAlertName(commonName))
    }

@get:StringRes
private val List<Alert>.kindName: Int
    get() = if (size == 1) R.string.assistant_chat_context_alert else R.string.assistant_chat_context_alerts

@get:ArrayRes
private val List<Alert>.firstQuestions: Int
    get() = if (size == 1) R.array.assistant_chat_start_alert else R.array.assistant_chat_start_alerts

@get:StringRes
private val ScreenContext.kindName: Int?
    get() =
        when (this) {
            ScreenContext.Nothing -> null
            is ScreenContext.Alerts -> R.string.assistant_chat_context_alerts
            is ScreenContext.OneAlert -> R.string.assistant_chat_context_alert
            is ScreenContext.Investigated -> alerts.kindName
            is ScreenContext.OneDashboard -> R.string.assistant_chat_context_dashboard
            is ScreenContext.Panel -> R.string.assistant_chat_context_panel
            is ScreenContext.Query -> R.string.assistant_chat_context_query
            is ScreenContext.Logs -> R.string.assistant_chat_context_logs
            is ScreenContext.Silences -> R.string.assistant_chat_context_silences
        }

/** The questions of an empty chat. They are texts of the app and cost no request. */
@get:ArrayRes
internal val ScreenContext.firstQuestions: Int
    get() =
        when (this) {
            ScreenContext.Nothing -> R.array.assistant_chat_start
            is ScreenContext.Alerts -> R.array.assistant_chat_start_alerts
            is ScreenContext.OneAlert -> R.array.assistant_chat_start_alert
            is ScreenContext.Investigated -> alerts.firstQuestions
            is ScreenContext.OneDashboard -> R.array.assistant_chat_start_dashboard
            is ScreenContext.Panel -> R.array.assistant_chat_start_panel
            is ScreenContext.Query -> R.array.assistant_chat_start_query
            is ScreenContext.Logs -> R.array.assistant_chat_start_logs
            is ScreenContext.Silences -> R.array.assistant_chat_start_silences
        }
