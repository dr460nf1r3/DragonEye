package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CPU_CHART
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardAtNow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.pictureWithText
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val DRAFT =
    AnnotationDraft(
        text = "Restarted web-1",
        tags = listOf("deploy", "web"),
        start = NOW - Duration.ofMinutes(40),
        end = null,
    )
private val FORM = EventSheet.Form(id = null, draft = DRAFT, knownTags = listOf("database", "maintenance", "network"))
private val PENDING =
    FIRING.copy(
        start = NOW - Duration.ofMinutes(35),
        end = FIRING.start,
        isFiring = false,
        isActive = false,
        labels = emptyMap(),
    )
private val EVENTS = listOf(OWN, FOREIGN, PENDING, FIRING)
private val PANEL =
    FullScreenPanelState.Content(
        panel = CPU_CHART,
        result = PanelResult(ready("web-1", middle = 30.0)),
        viewport = RANGE,
        isZoomed = false,
        isRangeApplicable = false,
        zone = UTC,
        problem = null,
        snapshot = null,
        events = EVENTS,
        isAddingAllowed = true,
    )
private val SETTINGS = EventSettings(listOf(BUILT_IN, DEPLOYMENTS), hasAlertStates = true, notices = emptyList())
private val PROBLEMS =
    EventSettings(
        queries =
            listOf(
                BUILT_IN,
                DEPLOYMENTS,
                annotationQuery("Outages", Source.Prometheus(sourceUid = "prometheus", expression = "up == bool 0")),
                annotationQuery("Tickets", Source.Unsupported),
            ),
        hasAlertStates = false,
        notices =
            listOf(
                EventNotice.Unsupported("Tickets"),
                EventNotice.Failed(BUILT_IN.name, StackError.Unreachable),
                EventNotice.Unfiltered("Outages"),
                EventNotice.Limited("Deployments", limit = 100),
                EventNotice.AlertsIncomplete,
            ),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class EventScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun dashboard() =
        picture("Events_dashboard") {
            val state = WORKING.copy(events = mapOf(PanelKey("cpu") to EVENTS), eventSettings = SETTINGS)
            DashboardAtNow(state)
        }

    @Test
    fun panel() = picture("Events_panel") { AtTime(NOW) { FullScreenPanelScreen(PANEL, onAction = {}) } }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun darkPanel() = picture("Events_panel_dark") { AtTime(NOW) { FullScreenPanelScreen(PANEL, onAction = {}) } }

    @Test
    fun created() =
        pictureWithText("Events_created", text = "Annotation added") {
            val desk = DeskState(notice = AnnotationNotice.Created(id = 1))
            AtTime(NOW) { FullScreenPanelScreen(PANEL, onAction = {}, desk = desk) }
        }

    @Test
    fun createdAfterClosing() =
        pictureWithText("Events_created_dashboard", text = "Annotation added") {
            val snackbars = remember { SnackbarHostState() }
            AnnotationNoticeEffect(
                notice = AnnotationNotice.Created(id = 1),
                snackbars = snackbars,
                onUndo = {},
                onConsume = {},
            )
            DashboardAtNow(state = WORKING, snackbars = snackbars)
        }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun details() = desk("Events_details", details(OWN))

    @Test
    fun severalDetails() = desk("Events_details_several", details(FOREIGN, PENDING, FIRING))

    @Test
    fun tooManyDetails() = desk("Events_details_too_many", details(FOREIGN).copy(hidden = 4_901))

    @Test
    @Config(qualifiers = PHONE_DARK, fontScale = 2f)
    fun largeDetails() = desk("Events_details_dark_large_font", details(OWN))

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun germanLargeAlert() =
        desk("Events_details_alert_german_large_font", details(FIRING.copy(end = NOW, isStartKnown = false)))

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun germanLargeDeletion() = desk("Events_deletion_german_large_font", details(OWN).copy(asked = OWN))

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun germanLargeForm() = desk("Events_form_german_large_font", FORM.copy(draft = DRAFT.copy(end = NOW)))

    @Test
    fun failedDeletion() = desk("Events_details_failed", details(OWN).copy(error = StackError.Unreachable))

    @Test
    fun deletion() = desk("Events_deletion", details(OWN).copy(asked = OWN))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun form() = desk("Events_form", FORM)

    @Test
    fun formWithRange() = desk("Events_form_range", FORM.copy(id = 1, draft = DRAFT.copy(end = NOW)))

    @Test
    @Config(qualifiers = PHONE_DARK, fontScale = 2f)
    fun largeForm() = desk("Events_form_dark_large_font", FORM)

    @Test
    fun failedForm() = desk("Events_form_failed", FORM.copy(error = StackError.Forbidden("no permission")))

    @Test
    fun formWithoutAnswer() = desk("Events_form_lost", FORM.copy(error = StackError.AnswerLost))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun germanFormWithoutAnswer() = desk("Events_form_lost_german_dark", FORM.copy(error = StackError.AnswerLost))

    @Test
    fun switches() = sheet("Events_switches", SETTINGS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun switchesWithNotices() = sheet("Events_switches_notices", PROBLEMS)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 1.5f)
    fun germanSwitches() = sheet("Events_switches_german_dark", PROBLEMS)

    private fun details(vararg events: ChartEvent) =
        EventSheet.Details(events.map { ShownEvent(it, isEditable = it == OWN, isDeletable = it == OWN) })

    private fun desk(
        name: String,
        sheet: EventSheet,
    ) = compose.windowPicture(name) {
        AtTime(NOW) { FullScreenPanelScreen(PANEL, onAction = {}) }
        EventWindows(
            desk = DeskState(sheet),
            zone = UTC,
            snackbars = remember { SnackbarHostState() },
            onSignIn = {},
            onAction = {},
        )
    }

    private fun sheet(
        name: String,
        settings: EventSettings,
    ) = compose.windowPicture(name) { AnnotationsSheet(settings, onAction = {}, onDismiss = {}) }
}
