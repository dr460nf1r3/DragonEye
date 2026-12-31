package org.dr460nf1r3.dragoneye.feature.silences.form

import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceProblem
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.feature.silences.DISK
import org.dr460nf1r3.dragoneye.feature.silences.HOUR
import org.dr460nf1r3.dragoneye.feature.silences.NODES
import org.dr460nf1r3.dragoneye.feature.silences.NOW
import org.dr460nf1r3.dragoneye.feature.silences.PROFILE
import org.dr460nf1r3.dragoneye.feature.silences.action.SilenceChange
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private const val TALL_DAY = "w400dp-h1440dp-notnight-xhdpi"
private const val TALL_NIGHT = "w400dp-h1440dp-night-xhdpi"

// The error is at the end of the form.
private const val WHOLE_FORM = "w400dp-h1800dp-notnight-xhdpi"
private const val WHOLE_FORM_NIGHT = "w400dp-h1800dp-night-xhdpi"

private val COUNTED =
    SilenceFormState.Editing(
        form =
            SilenceForm(
                matchers = listOf(DISK, NODES),
                end = NOW + HOUR,
                creator = "Dragon",
                comment = "New disks",
                period = SilencePeriod.ONE_HOUR,
            ),
        isNew = true,
        matched = MatchedAlerts.Found(List(7) { alert("DiskFull", instance = "node-$it") }),
    )
private val LATER = COUNTED.form.copy(start = NOW + HOUR, end = NOW + HOUR.multipliedBy(2))
private val WRONG =
    SilenceFormState.Editing(
        form =
            SilenceForm(
                start = NOW,
                matchers = listOf(DISK.copy(name = "", value = ""), NODES.copy(value = "node(")),
                end = NOW,
                creator = "",
                comment = "",
            ),
        isNew = true,
        matched = MatchedAlerts.NoMatchers,
        problems = SilenceProblem.entries.toSet() - SilenceProblem.MATCHES_EVERYTHING,
    )
private val SAVED =
    SilenceFormState.Saved(end = NOW + HOUR, change = SilenceChange(PROFILE, saved = null, before = null))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TALL_DAY)
class SilenceFormScreenScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h1640dp-notnight-xhdpi")
    fun count() = screen("Form_count_light", COUNTED)

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1640dp-night-xhdpi")
    fun countAtNight() = screen("Form_count_dark", COUNTED)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1640dp-notnight-xhdpi")
    fun german() = screen("Form_german", COUNTED)

    @Test
    fun problems() = screen("Form_problems_light", WRONG)

    @Test
    @Config(qualifiers = TALL_NIGHT)
    fun problemsAtNight() = screen("Form_problems_dark", WRONG)

    @Test
    @Config(qualifiers = "w400dp-h2360dp-notnight-xhdpi", fontScale = 2f)
    fun largeFont() = screen("Form_large_font", COUNTED)

    @Test
    @Config(qualifiers = "w400dp-h2360dp-notnight-xhdpi", fontScale = 2f)
    fun largeFontWithProblems() = screen("Form_problems_large_font", WRONG)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Form_wide", COUNTED.copy(form = LATER, isNew = false))

    @Test
    @Config(qualifiers = WHOLE_FORM)
    fun refused() = screen("Form_refused", COUNTED.copy(error = StackError.Forbidden(null)))

    @Test
    @Config(qualifiers = GERMAN + WHOLE_FORM_NIGHT)
    fun withoutNetworkInGerman() =
        screen("Form_no_network_german", COUNTED.copy(error = StackError.NoNetwork(NetworkState.NONE)))

    @Test
    @Config(qualifiers = WHOLE_FORM_NIGHT)
    fun withoutAnswer() = screen("Form_answer_lost", COUNTED.copy(error = StackError.AnswerLost))

    @Test
    @Config(qualifiers = GERMAN + WHOLE_FORM)
    fun withoutAnswerInGerman() = screen("Form_answer_lost_german", COUNTED.copy(error = StackError.AnswerLost))

    @Test
    @Config(qualifiers = PHONE)
    fun saved() = screen("Form_saved", SAVED)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun savedForLater() =
        screen("Form_saved_pending_dark", SAVED.copy(start = NOW + HOUR, end = NOW + HOUR.multipliedBy(2)))

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h1640dp-night-xhdpi")
    fun laterStart() = screen("Form_later_dark", COUNTED.copy(form = LATER))

    @Test
    @Config(qualifiers = "w400dp-h1300dp-notnight-xhdpi")
    fun activeSilence() = screen("Form_active", COUNTED.copy(isNew = false, hasStarted = true))

    @Test
    @Config(qualifiers = PHONE)
    fun undoWithoutAnswer() = screen("Form_undo_answer_lost", SAVED.copy(error = StackError.AnswerLost))

    @Test
    @Config(qualifiers = PHONE)
    fun confirmation() = dialog("Confirmation_light")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun confirmationAtNight() = dialog("Confirmation_dark")

    @Test
    @Config(qualifiers = PHONE)
    fun refusedConfirmation() = dialog("Confirmation_refused", UnlockResult.Dismissed)

    private fun screen(
        name: String,
        state: SilenceFormState,
    ) = picture(name) {
        SilenceFormScreen(state = state, zone = ZoneOffset.UTC, actions = SilenceFormActions(), hasBackButton = true)
    }

    private fun dialog(
        name: String,
        refusal: UnlockResult.Refused? = null,
    ) = screen(name, COUNTED.copy(question = Submission.NeedsConfirmation(alerts = 12, refusal = refusal)))
}
