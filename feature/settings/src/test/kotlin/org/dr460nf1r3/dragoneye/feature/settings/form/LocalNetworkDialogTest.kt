package org.dr460nf1r3.dragoneye.feature.settings.form

import android.Manifest
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PermissionDialog
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.assertTouchTargets
import org.dr460nf1r3.dragoneye.testing.screens.pathOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LocalNetworkDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val permission = PermissionDialog()
    private var answers = 0

    @Test
    fun `the explanation comes before the question of Android`() {
        show()
        compose.assertTouchTargets()
        captureScreenRoboImage(pathOf("ProfileForm_local_network"))
        assertEquals(emptyList<Any?>(), permission.requests)

        compose.onNodeWithText("Continue").performClick()

        assertEquals(listOf<Any?>(Manifest.permission.ACCESS_LOCAL_NETWORK), permission.requests)
        assertEquals("a refusal does not stop the form", 1, answers)
    }

    @Test
    fun `the user can go on without the question of Android`() {
        show()

        compose.onNodeWithText("Not now").performClick()

        assertEquals(emptyList<Any?>(), permission.requests)
        assertEquals(1, answers)
    }

    private fun show() {
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides permission) {
                Themed { LocalNetworkDialog(host = "grafana.local", onAnswer = { answers++ }) }
            }
        }
    }
}
