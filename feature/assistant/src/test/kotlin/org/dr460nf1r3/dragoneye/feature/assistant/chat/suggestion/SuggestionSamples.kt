package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NotificationValues
import org.dr460nf1r3.dragoneye.core.assistant.suggest.PanelPlace
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.feature.assistant.chat.FULL_DISK
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.SILENCE
import org.dr460nf1r3.dragoneye.testing.fakes.sampleSilence
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime

private val OLD_SILENCE = sampleSilence(SilenceState.ACTIVE)
private val OLD_ANNOTATION = AnnotationDraft(text = "Backup", tags = listOf("backup"), start = NOW)
private val NEW_ANNOTATION =
    AnnotationDraft(
        text = "Disk of db1 is full",
        tags = listOf("incident"),
        start = NOW,
        end = NOW + Duration.ofMinutes(30),
    )

private val PLACE = PanelPlace(dashboardUid = "db", panel = PanelKey("2"))

private val OLD_NOTIFICATIONS =
    NotificationValues(
        receivers = emptySet(),
        matchers = emptyList(),
        severities =
            AlertSeverity.entries.associateWith {
                SeverityRule(usual = Delivery.SOUND, quiet = Delivery.SILENT)
            },
        quietHours = null,
    )

/** One of each kind, with a value of each field that only this suggestion has. */
internal val ACTIONS: List<SuggestedAction> =
    listOf(
        SuggestedAction
            .Acknowledge(
                alerts = listOf("DiskFull"),
                matchers = SILENCE.matchers,
                minutes = 60,
                comment = "I look at it.",
            ),
        SILENCE,
        SuggestedAction
            .ChangeSilence(before = OLD_SILENCE, matchers = SILENCE.matchers, minutes = 90, comment = "Longer work"),
        SuggestedAction.ExtendSilence(OLD_SILENCE, minutes = 120),
        SuggestedAction.EndSilence(OLD_SILENCE),
        SuggestedAction.CreateAnnotation(
            dashboardUid = "db",
            dashboard = "Databases",
            panelId = 2,
            panel = "Free space",
            values = NEW_ANNOTATION,
            place = PLACE,
        ),
        SuggestedAction.ChangeAnnotation(id = 1, before = OLD_ANNOTATION, after = NEW_ANNOTATION, place = PLACE),
        SuggestedAction.DeleteAnnotation(id = 1, before = OLD_ANNOTATION),
        SuggestedAction.Star(uid = "db", dashboard = "Databases", isStarred = true),
        SuggestedAction.SaveQuery(
            query = QueryLog.Saved(name = "Full disks", expression = FULL_DISK, mode = ConsoleQuery.Mode.GRAPH),
            before = QueryLog.Saved(name = "Full disks", expression = "up", mode = ConsoleQuery.Mode.TABLE),
        ),
        SuggestedAction.ChangeNotifications(
            before = OLD_NOTIFICATIONS,
            after =
                OLD_NOTIFICATIONS.copy(
                    receivers = setOf("team-db"),
                    severities =
                        OLD_NOTIFICATIONS.severities +
                            (AlertSeverity.INFO to SeverityRule(usual = Delivery.NONE, quiet = Delivery.NONE)),
                    quietHours =
                        QuietHours(
                            start = LocalTime.of(22, 0),
                            end = LocalTime.of(6, 0),
                            days = setOf(DayOfWeek.MONDAY),
                        ),
                ),
        ),
    )
