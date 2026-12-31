package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.REBOOT
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val BACKUP =
    REBOOT.copy(name = "Backup window", matchers = listOf(LabelMatcher(name = "job", value = "backup")), minutes = 120)
private val UPGRADE = REBOOT.copy(name = "Database upgrade", matchers = listOf(NODES), minutes = 240)
private val TEMPLATES = TemplateListState(listOf(BACKUP, UPGRADE, REBOOT))
private val EDITING = SilenceTemplateState(REBOOT, isNew = true)
private val WRONG =
    SilenceTemplateState(
        template = REBOOT.copy(matchers = emptyList(), minutes = 240, comment = ""),
        isNew = false,
        problems = setOf(TemplateProblem.NAME_IN_USE, TemplateProblem.MATCHES_EVERYTHING),
        error = StackError.StorageFailed,
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TemplateScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun sheet() = sheet("Templates_light", TEMPLATES)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun sheetAtNight() = sheet("Templates_dark", TEMPLATES)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun sheetWithLargeFont() = sheet("Templates_german_large_font", TEMPLATES.copy(error = StackError.StorageFailed))

    @Test
    fun form() = screen("Template_light", EDITING)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun formAtNight() = screen("Template_dark", EDITING)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun problems() = screen("Template_problems_german", WRONG)

    @Test
    fun duration() = duration("Duration_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun durationAtNight() = duration("Duration_dark")

    private fun duration(name: String) =
        compose.windowPicture(name) { DurationDialog(minutes = 30, onChoose = {}, onDismiss = {}) }

    private fun screen(
        name: String,
        state: SilenceTemplateState,
    ) = picture(name) { SilenceTemplateScreen(state, SilenceTemplateActions(), hasBackButton = true) }

    private fun sheet(
        name: String,
        state: TemplateListState,
    ) = picture(name) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Box(Modifier.padding(top = MaterialTheme.spacing.sheetMargin)) {
                TemplateChoices(state, TemplateListActions(), onClose = {})
            }
        }
    }
}
