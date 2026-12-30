package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.fakes.SampleBackup
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LIGHT = "notnight-xhdpi"
private const val DARK = "night-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackupScreenshotTest {
    /** Only for the images with the endless movement of the loading indicator, which [picture] waits for. */
    @get:Rule
    val compose = createComposeRule()

    private val form = CreatePage.Form(profiles = 3)
    private val summary = RestorePage.Summary(SampleBackup(), ownProfiles = 2)

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h178dp-$DARK")
    fun section() =
        picture("Backup_section") {
            Surface { BackupSection(BackupActions(), Modifier.padding(MaterialTheme.spacing.screenMargin)) }
        }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h448dp-$DARK")
    fun create() = create("Backup_create_dark", form)

    @Test
    @Config(qualifiers = "w400dp-h448dp-$LIGHT")
    fun createInLight() = create("Backup_create_light", form)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h484dp-$LIGHT")
    fun createInGerman() = create("Backup_create_german", form)

    @Test
    @Config(qualifiers = "w400dp-h875dp-$LIGHT", fontScale = 2f)
    fun createWithLargeFont() =
        create("Backup_create_large_font", form.copy(problem = CreateProblem.Locked(UnlockResult.Dismissed)))

    @Test
    @Config(qualifiers = "w400dp-h448dp-$LIGHT")
    fun createIsBusy() =
        busy("Backup_create_busy") {
            CreateContent(page = form.copy(isBusy = true), actions = CreateActions(), onClose = {}, modifier = it)
        }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h404dp-$DARK")
    fun createWithoutPassword() {
        compose.setContent {
            Themed { Sheet { CreateContent(page = form, actions = CreateActions(), onClose = {}, modifier = it) } }
        }
        compose.press("Encrypt with a password")
        compose.windowPicture("Backup_risk_dark")
    }

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h292dp-$LIGHT")
    fun question() {
        compose.setContent {
            Themed { Sheet { CreateContent(page = form, actions = CreateActions(), onClose = {}, modifier = it) } }
        }
        compose.press("Mit Passwort verschlüsseln")
        compose.press("Ort auswählen")
        compose.windowPicture("Backup_question_german")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h248dp-$DARK")
    fun ready() = create("Backup_ready", CreatePage.Ready(isEncrypted = true, problem = SaveProblem.NOT_WRITTEN))

    @Test
    @Config(qualifiers = "w400dp-h200dp-$LIGHT")
    fun done() = create("Backup_done", CreatePage.Done(isEncrypted = true))

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h276dp-$DARK")
    fun lost() = create("Backup_lost_german", CreatePage.Lost(isFileLeft = true))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h532dp-$DARK")
    fun restore() = restore("Restore_summary_dark", summary)

    @Test
    @Config(qualifiers = "w400dp-h532dp-$LIGHT")
    fun restoreInLight() = restore("Restore_summary_light", summary)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h532dp-$LIGHT")
    fun restoreOnNewPhone() = restore("Restore_summary_german", summary.copy(ownProfiles = 0))

    @Test
    @Config(qualifiers = "w400dp-h915dp-$LIGHT", fontScale = 2f)
    fun restoreWithLargeFont() =
        restore("Restore_summary_large_font", summary.copy(refusal = UnlockResult.Failed("Too many attempts")))

    @Test
    @Config(qualifiers = "w400dp-h336dp-$LIGHT")
    fun restoreWithoutProfile() =
        restore("Restore_no_profile", summary.copy(backup = SampleBackup(profiles = emptyList())))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h300dp-$DARK")
    fun password() = restore("Restore_password", RestorePage.Password(isWrong = true))

    @Test
    @Config(qualifiers = "w400dp-h280dp-$LIGHT")
    fun calculation() = busy("Restore_password_busy", RestorePage.Password(isBusy = true))

    @Test
    @Config(qualifiers = "w400dp-h200dp-$LIGHT")
    fun unusable() = restore("Restore_unreadable", RestorePage.Unusable(FileProblem.NO_BACKUP))

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h264dp-$DARK")
    fun tooNew() = restore("Restore_too_new_german", RestorePage.Unusable(FileProblem.TOO_NEW))

    @Test
    @Config(qualifiers = "w400dp-h192dp-$DARK")
    fun running() = busy("Restore_running_dark", RestorePage.Restoring)

    @Test
    @Config(qualifiers = "w400dp-h220dp-$LIGHT")
    fun failed() = restore("Restore_failed", RestorePage.Failed)

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h200dp-$DARK")
    fun card() =
        picture("Restore_card") {
            Surface { RestoredCard(3, onClose = {}, Modifier.padding(MaterialTheme.spacing.screenMargin)) }
        }

    private fun create(
        name: String,
        page: CreatePage,
    ) = sheet(name) { modifier ->
        CreateContent(page = page, actions = CreateActions(), onClose = {}, modifier = modifier)
    }

    private fun restore(
        name: String,
        page: RestorePage,
    ) = sheet(name) { modifier ->
        RestoreContent(page = page, actions = RestoreActions(), onClose = {}, modifier = modifier)
    }

    private fun busy(
        name: String,
        page: RestorePage,
    ) = busy(name) { modifier ->
        RestoreContent(page = page, actions = RestoreActions(), onClose = {}, modifier = modifier)
    }

    private fun busy(
        name: String,
        content: @Composable (Modifier) -> Unit,
    ) = compose.windowPicture(name) { Sheet(content) }

    private fun sheet(
        name: String,
        content: @Composable (Modifier) -> Unit,
    ) = picture(name) { Sheet(content) }
}

@Composable
private fun Sheet(content: @Composable (Modifier) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        content(Modifier.padding(top = MaterialTheme.spacing.sheetMargin))
    }
}
