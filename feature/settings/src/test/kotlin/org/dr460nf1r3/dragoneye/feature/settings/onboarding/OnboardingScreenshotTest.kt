package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import org.dr460nf1r3.dragoneye.feature.settings.PHONE
import org.dr460nf1r3.dragoneye.feature.settings.PHONE_AT_NIGHT
import org.dr460nf1r3.dragoneye.feature.settings.captureScreen
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileForm
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.captureForm
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class OnboardingScreenshotTest {
    @Test
    fun welcome() = captureScreen("Onboarding_welcome_light") { WelcomeScreen(onStart = {}) }

    @Test
    fun question() = captureQuestion("Onboarding_updates_light")

    @Test
    @Config(qualifiers = PHONE_AT_NIGHT)
    fun questionInDark() = captureQuestion("Onboarding_updates_dark")

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-notnight-xhdpi", fontScale = 1.5f)
    fun questionInLowWindow() = captureQuestion("Onboarding_updates_low")

    @Test
    fun profile() =
        captureForm(
            name = "Onboarding_profile_light",
            state = ProfileFormState.Editing(ProfileForm(), isNew = true),
            step = OnboardingStep.PROFILE,
        )

    private fun captureQuestion(name: String) = captureScreen(name) { UpdateQuestionScreen(onBack = {}, onChoose = {}) }
}
