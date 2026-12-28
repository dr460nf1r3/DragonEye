package org.dr460nf1r3.dragoneye.feature.settings.overview

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AppearanceSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val application: Application = RuntimeEnvironment.getApplication()
    private var appearance by mutableStateOf(Appearance())

    @Before
    fun open() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                Column {
                    AppearanceChoices(
                        appearance = appearance,
                        actions =
                            AppearanceActions(
                                onChooseMode = { appearance = appearance.copy(mode = it) },
                                onChooseColors = { appearance = appearance.copy(colors = it) },
                            ),
                    )
                    LanguageRow()
                }
            }
        }
    }

    @Test
    fun `the colours and the theme are two choices`() {
        compose.onNodeWithText("Like Android").assertIsOn()
        compose.onNodeWithText("Wallpaper colours").assertIsOn()

        compose.onNodeWithText("DragonEye colours").performClick()
        compose.onNodeWithText("Dark").performClick()

        assertEquals(Appearance(ThemeColors.BRAND, ThemeMode.DARK), compose.runOnIdle { appearance })
    }

    @Test
    fun `the language opens the page of Android for this app`() {
        compose.onNodeWithText("Language").performClick()

        val opened = shadowOf(application).nextStartedActivity
        assertEquals(
            Settings.ACTION_APP_LOCALE_SETTINGS to "package:${application.packageName}",
            opened.action to opened.dataString,
        )
    }

    @Test
    fun `a phone without that page opens the page of the app`() {
        shadowOf(application).checkActivities(true)
        val details = ComponentName("com.android.settings", "Details")
        val filter =
            IntentFilter(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                addDataScheme("package")
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        shadowOf(application.packageManager).run {
            addActivityIfNotPresent(details)
            addIntentFilterForActivity(details, filter)
        }

        compose.onNodeWithText("Language").performClick()

        assertEquals(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            shadowOf(application).nextStartedActivity.action,
        )
    }
}
