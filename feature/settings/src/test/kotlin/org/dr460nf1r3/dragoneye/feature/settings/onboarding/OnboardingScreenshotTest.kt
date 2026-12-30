package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileForm
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormState
import org.dr460nf1r3.dragoneye.feature.settings.form.captureForm
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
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
@Config(qualifiers = PHONE)
class OnboardingScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun welcome() = picture("Onboarding_welcome") { WelcomeScreen(onStart = {}, onRestore = {}) }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun welcomeInGerman() = picture("Onboarding_welcome_german") { WelcomeScreen(onStart = {}, onRestore = {}) }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun questionInGerman() = captureQuestion("Onboarding_updates_german")

    @Test
    fun question() = captureQuestion("Onboarding_updates_light")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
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

    private fun captureQuestion(name: String) = picture(name) { UpdateQuestionScreen(onBack = {}, onChoose = {}) }
}
