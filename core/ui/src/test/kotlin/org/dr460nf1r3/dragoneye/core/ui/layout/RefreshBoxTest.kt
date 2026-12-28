package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Text
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RefreshBoxTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a pull loads again and is felt once`() {
        val haptics = FeltHaptics()
        var refreshes = 0
        compose.setContent {
            Themed(haptics = haptics) {
                RefreshList(isRefreshing = false, onRefresh = { refreshes++ }, insets = PaddingValues(0.dp)) {
                    item { Text("First") }
                }
            }
        }

        compose.onRoot().performTouchInput { swipeDown() }
        compose.waitForIdle()

        assertEquals(1 to listOf(HapticFeedbackType.Confirm), refreshes to haptics.felt)
    }
}
