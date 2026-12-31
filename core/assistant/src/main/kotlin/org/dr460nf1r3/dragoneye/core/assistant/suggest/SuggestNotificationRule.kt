package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.assistant.read.MATCHER_MEANING
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.fail
import org.dr460nf1r3.dragoneye.core.assistant.tool.matchersIn
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeParseException

internal class SuggestNotificationRule(
    private val source: AlertSource,
    private val store: NotificationStore,
    private val actions: SuggestedActions,
) : Tool<SuggestNotificationRule.Input>(
        ToolName.SUGGEST_NOTIFICATION_RULE,
        Input.serializer(),
        "Suggests how this phone tells about alerts. Each field replaces the value of now, and a missing one stays. " +
            "It does not change the stack, and it changes nothing until the user taps the button.",
    ) {
    override fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall {
        val matchers = input.matchers?.let(::matchersIn)
        val quiet = input.quietHours?.toQuietHours()
        return PreparedCall {
            val before = notificationValuesOf(store.state(profile.id).first(), store.rules.first())
            val severities =
                input.severities.associate { it.severity to SeverityRule(usual = it.usual, quiet = it.quiet) }
            val after =
                NotificationValues(
                    receivers = input.receivers?.let { known(profile, it) } ?: before.receivers,
                    matchers = matchers ?: before.matchers,
                    severities = before.severities + severities,
                    quietHours = if (input.hasNoQuietHours) null else quiet ?: before.quietHours,
                )
            if (after == before) fail("The notifications are already like this: ${before.forModel()}")
            actions.suggest(profile, SuggestedAction.ChangeNotifications(before, after))
        }
    }

    private suspend fun known(
        profile: Profile,
        receivers: Set<String>,
    ): Set<String> {
        val all = source.receivers(profile).orFail()
        val unknown = receivers - all.toSet()
        if (unknown.isNotEmpty()) fail("Alertmanager has no receiver $unknown. It has $all.")
        return receivers
    }

    private fun Quiet.toQuietHours() = QuietHours(start = timeOf(start), end = timeOf(end), days = days)

    private fun timeOf(text: String): LocalTime =
        try {
            LocalTime.parse(text)
        } catch (_: DateTimeParseException) {
            fail("`$text` is no time of the day. Write one such as `22:30`.")
        }

    @Serializable
    data class Input(
        @Meaning("Only alerts of these receivers of Alertmanager. Empty is all receivers.")
        val receivers: Set<String>? = null,
        @Meaning("Only alerts that match. Empty is all alerts. $MATCHER_MEANING")
        val matchers: List<String>? = null,
        @Meaning("How loud the alerts of a severity are.")
        val severities: List<Loudness> = emptyList(),
        val quietHours: Quiet? = null,
        @Meaning("True removes the quiet hours.")
        val hasNoQuietHours: Boolean = false,
    )

    @Serializable
    data class Loudness(
        val severity: AlertSeverity,
        @Meaning("Outside the quiet hours.")
        val usual: Delivery,
        @Meaning("In the quiet hours.")
        val quiet: Delivery,
    )

    @Serializable
    data class Quiet(
        @Meaning("A time of the day such as `22:30`.")
        val start: String,
        @Meaning("A time of the day. It can be on the next day.")
        val end: String,
        @Meaning("The days on which the quiet hours start.")
        val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    )
}
