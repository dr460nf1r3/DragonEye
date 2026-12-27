package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.Option
import org.dr460nf1r3.dragoneye.feature.notifications.component.Options
import org.dr460nf1r3.dragoneye.feature.notifications.component.RadioRows
import org.dr460nf1r3.dragoneye.feature.notifications.component.Section
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsActions
import java.time.ZoneId

private val PERIODS = listOf(15, 30, 60)

/** The part of the screen that is only about the active profile. */
@Composable
internal fun ProfileSections(
    settings: ProfileSettings,
    zone: ZoneId,
    actions: NotificationSettingsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Section(settings.name) { StatusCard(settings, zone, actions) }
        if (settings.hasRelay) {
            PushSections(settings, actions)
        } else {
            PollingSection(settings, actions)
        }
        if (settings.choice != PushChoice.OFF && settings.status != PushStatus.NoAlertmanager) {
            ReceiversSection(settings, actions)
        }
    }
}

@Composable
private fun PushSections(
    settings: ProfileSettings,
    actions: NotificationSettingsActions,
) {
    Section(stringResource(R.string.notifications_service)) {
        RadioRows(
            options =
                Options(
                    all = PushChoice.entries.filter { settings.isPossible(it) }.map { it.option(settings) },
                    chosen = settings.choice,
                ),
            onChoose = actions.onChoose,
        )
    }
    val (installed, current) = settings.distributors
    if (settings.choice in listOf(PushChoice.AUTOMATIC, PushChoice.UNIFIED_PUSH) && installed.size > 1) {
        Section(stringResource(R.string.notifications_distributor)) {
            RadioRows(
                options =
                    Options(
                        installed.map { Option<String?>(value = it.packageName, name = it.name) },
                        current?.packageName,
                    ),
                onChoose = { chosen ->
                    installed.find { it.packageName == chosen }?.let(actions.onChooseDistributor)
                },
            )
        }
    }
}

// A choice of the user stays in the list, also if this version of the app does not have the push service.
private fun ProfileSettings.isPossible(option: PushChoice): Boolean =
    option == choice || option != PushChoice.FCM || PushWay.FCM in ways

@Composable
private fun PushChoice.option(settings: ProfileSettings): Option<PushChoice> =
    when (this) {
        PushChoice.AUTOMATIC -> {
            val hint =
                if (PushWay.FCM in settings.ways) {
                    R.string.notifications_automatic_hint
                } else {
                    R.string.notifications_automatic_only
                }
            Option(value = this, name = stringResource(R.string.notifications_automatic), hint = stringResource(hint))
        }

        PushChoice.FCM -> {
            Option(
                value = this,
                name = stringResource(PushWay.FCM.label),
                hint = stringResource(R.string.notifications_fcm_hint),
            )
        }

        PushChoice.UNIFIED_PUSH -> {
            Option(
                value = this,
                name = stringResource(PushWay.UNIFIED_PUSH.label),
                hint = stringResource(R.string.notifications_unifiedpush_hint),
            )
        }

        PushChoice.OFF -> {
            Option(this, stringResource(R.string.notifications_choice_off))
        }
    }

// Without a relay there is no push service, so the period and Off are one choice. Null is Off.
@Composable
private fun PollingSection(
    settings: ProfileSettings,
    actions: NotificationSettingsActions,
) {
    val isOff = settings.choice == PushChoice.OFF
    Section(stringResource(R.string.notifications_delivery)) {
        RadioRows(
            options =
                Options(
                    all =
                        PERIODS.map { period ->
                            Option<Int?>(
                                value = period,
                                name = pluralStringResource(R.plurals.notifications_minutes, period, period),
                            )
                        } +
                            Option(value = null, name = stringResource(R.string.notifications_choice_off)),
                    chosen = settings.pollingMinutes.takeUnless { isOff },
                ),
            onChoose = { minutes ->
                if (minutes != null) actions.onChoosePeriod(minutes)
                if (isOff != (minutes == null)) {
                    actions.onChoose(if (minutes == null) PushChoice.OFF else PushChoice.AUTOMATIC)
                }
            },
        )
    }
}
