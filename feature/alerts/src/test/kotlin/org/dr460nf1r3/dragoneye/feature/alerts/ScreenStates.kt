package org.dr460nf1r3.dragoneye.feature.alerts

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertGroup
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.Attempt
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceChoice
import org.dr460nf1r3.dragoneye.feature.alerts.action.Undo
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListState
import org.dr460nf1r3.dragoneye.feature.alerts.list.ListChoice
import org.dr460nf1r3.dragoneye.feature.alerts.list.toListState
import java.time.Duration

internal val ALERTS =
    listOf(
        alert(instance = "web-1:9100"),
        alert(instance = "web-2:9100", minutes = 95).silencedBy(silence()),
        alert(
            name = "FilesystemAlmostFull",
            instance = "db-1:9100",
            severity = "warning",
            minutes = 300,
            summary = "Less than 5 % is free on /var/lib/postgresql of db-1, and it is full in about 3 hours",
        ),
        alert(name = "CertificateExpires", instance = "proxy", severity = "info", summary = "12 days left"),
        alert(
            name = "BackupMissing",
            instance = "nas",
            severity = null,
            state = AlertState.INHIBITED,
            summary = "No backup",
        ),
    )

internal fun loaded(alerts: List<Alert> = ALERTS) =
    AlertFeed.State.Loaded(
        profile = PROFILE,
        alerts = alerts,
        time = DataTime(NOW),
        now = NOW,
        silences = mapOf(silence().id to silence()),
    )

/** The groups of a list that shows one profile. */
internal val AlertListState.Content.groups: List<AlertGroup> get() = parts.single().groups

internal fun listState(
    loaded: AlertFeed.State = loaded(),
    choice: ListChoice = ListChoice(),
): AlertListState = loaded.toListState(choice)

/** The sheet for the first alert. */
internal fun silenceChoice() =
    SilenceChoice.Shared(
        profile = PROFILE.id,
        alerts = ALERTS.take(1),
        labels = ALERTS[0].labels,
        leftOut = emptyList(),
        matched = 1,
        openedAt = NOW,
    )

internal val ACKNOWLEDGED =
    ActionNotice.Done(
        attempt = Attempt(PROFILE, ALERTS, AlertAction.Acknowledge(ALERTS.take(1))),
        alerts = 1,
        end = NOW + Duration.ofMinutes(30),
        undo = Undo.Expire(SilenceId("s2")),
    )

/** The phone has had no network since the last alerts, which are 4 hours old. */
internal fun keptAlerts(alerts: List<Alert> = ALERTS) =
    loaded(alerts.map { it.copy(startedAt = it.startedAt - Duration.ofHours(4)) }).copy(
        time = DataTime(NOW - Duration.ofHours(4), isOutdated = true),
        problem = StackError.NoNetwork(NetworkState.NONE),
    )
