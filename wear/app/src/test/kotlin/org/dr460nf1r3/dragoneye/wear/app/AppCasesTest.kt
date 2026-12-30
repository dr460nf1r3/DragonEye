package org.dr460nf1r3.dragoneye.wear.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.ALERT_OVER
import org.dr460nf1r3.dragoneye.testing.fakes.ALL_CLEAR
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.fakes.WATCH_CASES
import org.dr460nf1r3.dragoneye.testing.fakes.WatchCase
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertScreen
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsReactions
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsScreen
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsState
import org.dr460nf1r3.dragoneye.wear.app.alerts.AmbientScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config

// So high that the list has all its parts at once.
private const val WHOLE_LIST = "w227dp-h2000dp-round-watch"

/** The list, an open alert and the dimmed display in each state of the data. `TileCasesTest` has the same cases. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = WHOLE_LIST)
class AppCasesTest(
    private val case: WatchCase,
) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shown = AlertsState.Shown(case.data, case.now)
    private val target = PhoneTarget(SAMPLE_WATCH_ALERTS.profile, SAMPLE_WATCH_ALERT.fingerprint)

    @Test
    fun `the list only says what the watch knows, and good news one time for each profile that has them`() =
        says(case.says, allClears = shown.groups.count { it is WatchState.Empty }) {
            AlertsScreen(shown, AlertsReactions())
        }

    @Test
    fun `the dimmed display only says what the watch knows`() = says(case.says) { AmbientScreen { shown } }

    @Test
    fun `an open alert only ends if the watch knows it`() =
        says(case.saysOfAlert) {
            AlertScreen(shown = shown, target = target, isUnsure = false, reactions = AlertsReactions())
        }

    private fun says(
        text: String?,
        allClears: Int = if (text == ALL_CLEAR) 1 else 0,
        screen: @Composable () -> Unit,
    ) {
        compose.setContent { WatchFrame(screen) }
        if (text != null && text != ALL_CLEAR) compose.onNode(hasText(text)).assertExists()
        compose.onAllNodes(hasText(ALL_CLEAR)).assertCountEquals(allClears)
        compose.onAllNodes(hasText(ALERT_OVER)).assertCountEquals(if (text == ALERT_OVER) 1 else 0)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases() = WATCH_CASES
    }
}
