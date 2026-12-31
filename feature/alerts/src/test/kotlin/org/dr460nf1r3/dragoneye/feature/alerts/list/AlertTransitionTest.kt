package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.testing.screens.TransitionStage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class AlertTransitionTest {
    @get:Rule
    val compose = createComposeRule()

    private val stage = TransitionStage(compose)
    private val row get() = compose.onNode(hasText("web-1:9100 does not answer"))

    @Before
    fun show() {
        stage.show { elements ->
            AlertListScreen(
                state = listState(),
                running = ActionState(),
                actions =
                    AlertListActions(
                        links =
                            AlertLinks(
                                onOpenAlert = { profile, alert ->
                                    stage.open(AlertKey(fingerprint = alert.value, profile = profile.value))
                                },
                            ),
                    ),
                sharedElements = elements,
            )
        }
    }

    @Test
    fun `the row becomes the alert`() = stage.assertBecomesDetail(row)

    @Test
    fun `back brings the alert to its row again`() = stage.assertComesBack(row)
}
