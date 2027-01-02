package org.dr460nf1r3.dragoneye.feature.alerts.summary

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.keptAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.loaded
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_DARK)
class SummaryRowsScreenshotTest {
    @Test
    fun one() = rows("Summary_one_dark", ALERTS.take(1))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun several() = rows("Summary_several_german", ALERTS.take(3) + ALERTS[3])

    @Test
    fun kept() = rows("Summary_kept_dark", ALERTS.take(1), keptAlerts())

    @Test
    fun failed() = rows("Summary_failed_dark", ALERTS.take(1), AlertFeed.State.Failed(StackError.SignedOut))

    private fun rows(
        name: String,
        alerts: List<Alert>,
        state: AlertFeed.State = loaded(ALERTS.take(3)),
    ) = picture(name) {
        AtTime(NOW) {
            SummaryRows(
                alerts = SummarizedAlerts(PROFILE.id, alerts),
                state = state,
                running = ActionState(),
                links = AlertLinks(),
                onRefresh = {},
                onEvent = {},
            )
        }
    }
}
