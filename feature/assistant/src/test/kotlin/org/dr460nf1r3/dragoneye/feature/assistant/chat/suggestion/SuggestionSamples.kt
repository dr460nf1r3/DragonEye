package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NamedTarget
import org.dr460nf1r3.dragoneye.core.assistant.suggest.NotificationValues
import org.dr460nf1r3.dragoneye.core.assistant.suggest.PanelPlace
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationTarget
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

private val PANEL =
    NamedTarget.Panel(
        target = AnnotationTarget.OfPanel(dashboardUid = "db", panelId = 2),
        dashboard = "Databases",
        panel = "Free space",
        place = PLACE,
    )

/** New annotations that no screen has a form for. */
internal val WITHOUT_PANEL: List<SuggestedAction> =
    listOf(
        NamedTarget.Dashboard(AnnotationTarget.OfDashboard("db"), "Databases"),
        NamedTarget.Organisation,
    ).map { SuggestedAction.CreateAnnotation(it, NEW_ANNOTATION) }

/** What an investigation suggests with its verdict. */
internal val CAUSE =
    SuggestedAction.CreateAnnotation(
        target = PANEL,
        values =
            AnnotationDraft(
                text = "The backup of 11:20 filled the disk of db1. Its free space fell from 40 GB to 0.",
                tags = listOf("root-cause"),
                start = NOW - Duration.ofMinutes(40),
            ),
    )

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
        SuggestedAction.CreateAnnotation(PANEL, NEW_ANNOTATION),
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
