package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.notifications.R
import java.time.Instant
import java.time.ZoneId

@get:StringRes
internal val PushWay.label: Int
    get() =
        when (this) {
            PushWay.FCM -> R.string.notifications_fcm
            PushWay.UNIFIED_PUSH -> R.string.notifications_unifiedpush
        }

@Composable
internal fun ProfileSettings.notice(zone: ZoneId): Notice =
    when (status) {
        PushStatus.Off -> {
            notice(
                severity = Severity.NEUTRAL,
                title = R.string.notifications_off,
                text = R.string.notifications_off_hint,
            )
        }

        PushStatus.NoAlertmanager -> {
            notice(
                severity = Severity.WARNING,
                title = R.string.notifications_no_alertmanager,
                text = R.string.notifications_no_alertmanager_hint,
            )
        }

        is PushStatus.Polling -> {
            Notice(
                severity = Severity.INFO,
                title =
                    pluralStringResource(
                        id = R.plurals.notifications_polling,
                        count = status.minutes,
                        status.minutes,
                    ),
                text = stringResource(R.string.notifications_polling_hint),
            )
        }

        PushStatus.Registering -> {
            notice(
                severity = Severity.INFO,
                title = R.string.notifications_registering,
                text = R.string.notifications_registering_hint,
            )
        }

        is PushStatus.Registered -> {
            Notice(
                severity = Severity.OK,
                title = stringResource(R.string.notifications_registered),
                text =
                    stringResource(R.string.notifications_registered_way, stringResource(status.way.label)) +
                        status.at.asLastRegistration(zone),
            )
        }

        is PushStatus.Failed -> {
            val words = problem(status)
            words.copy(text = words.text + status.lastRegistration?.asLastRegistration(zone).orEmpty())
        }
    }

@Composable
private fun ProfileSettings.problem(status: PushStatus.Failed): Notice =
    when (status.problem) {
        PushProblem.NOT_AVAILABLE -> {
            serviceMissing()
        }

        PushProblem.RELAY_UNREACHABLE -> {
            notice(
                severity = Severity.CRITICAL,
                title = R.string.notifications_relay_unreachable,
                text = R.string.notifications_relay_unreachable_hint,
            )
        }

        PushProblem.TOO_MANY_DEVICES -> {
            Notice(
                severity = Severity.CRITICAL,
                title = stringResource(R.string.notifications_too_many_devices),
                text = tooManyDevices(status.refusal),
            )
        }

        PushProblem.RELAY_BUSY -> {
            notice(
                severity = Severity.WARNING,
                title = R.string.notifications_relay_busy,
                text = R.string.notifications_relay_busy_hint,
            )
        }

        PushProblem.RELAY_REFUSED -> {
            notice(
                severity = Severity.CRITICAL,
                title = R.string.notifications_relay_refused,
                text = R.string.notifications_relay_refused_hint,
            )
        }

        PushProblem.SERVICE_FAILED -> {
            notice(
                severity = Severity.CRITICAL,
                title = R.string.notifications_service_failed,
                text = R.string.notifications_service_failed_hint,
            )
        }

        PushProblem.ACTION_REQUIRED -> {
            val name = distributors.current?.name ?: stringResource(R.string.notifications_the_distributor)
            Notice(
                severity = Severity.WARNING,
                title = stringResource(R.string.notifications_action_required),
                text = stringResource(R.string.notifications_action_required_hint, name),
            )
        }

        PushProblem.UNREGISTERED -> {
            notice(
                severity = Severity.CRITICAL,
                title = R.string.notifications_unregistered,
                text = R.string.notifications_unregistered_hint,
            )
        }
    }

@Composable
private fun ProfileSettings.serviceMissing(): Notice =
    if (isDistributorMissing) {
        notice(
            severity = Severity.WARNING,
            title = R.string.notifications_choose_distributor,
            text = R.string.notifications_choose_distributor_hint,
        )
    } else {
        notice(
            severity = Severity.CRITICAL,
            title = R.string.notifications_unavailable,
            text = wayToPushService(),
        )
    }

@Composable
@ReadOnlyComposable
private fun ProfileSettings.tooManyDevices(refusal: String?): String {
    val limit =
        account?.run {
            pluralStringResource(R.plurals.notifications_device_limit, count = maxDevices, maxDevices)
        }
    val advice = stringResource(R.string.notifications_too_many_devices_hint)
    return listOfNotNull(refusal?.let { "$it." }, limit, advice).joinToString(separator = " ")
}

/** Only the choice of the user is missing, so another attempt changes nothing. */
internal val ProfileSettings.isDistributorMissing: Boolean
    get() =
        status is PushStatus.Failed &&
            status.problem == PushProblem.NOT_AVAILABLE &&
            choice != PushChoice.FCM &&
            distributors.installed.isNotEmpty() &&
            distributors.current == null

@StringRes
private fun ProfileSettings.wayToPushService(): Int =
    when {
        choice == PushChoice.FCM -> R.string.notifications_unavailable_fcm
        distributors.installed.isEmpty() -> R.string.notifications_unavailable_install
        else -> R.string.notifications_unavailable_retry
    }

@Composable
private fun notice(
    severity: Severity,
    @StringRes title: Int,
    @StringRes text: Int,
): Notice = Notice(severity = severity, title = stringResource(title), text = stringResource(text))

// It is a line of its own below another text.
@Composable
@ReadOnlyComposable
private fun Instant.asLastRegistration(zone: ZoneId): String =
    "\n" + stringResource(R.string.notifications_last_registration, timeText(zone).moment(this))
