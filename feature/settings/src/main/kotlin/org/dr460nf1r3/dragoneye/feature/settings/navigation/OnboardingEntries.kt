package org.dr460nf1r3.dragoneye.feature.settings.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.UpdateQuestionRoute
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.WelcomeRoute

/** The pages before the form of the first profile. Each one is a screen, so the back gesture works as everywhere. */
internal fun EntryProviderScope<NavKey>.onboardingEntries(navigator: Navigator) {
    entry<WelcomeKey> {
        WelcomeRoute(onStart = { navigator.open(UpdateQuestionKey) }, onLeave = navigator::back)
    }
    entry<UpdateQuestionKey> {
        UpdateQuestionRoute(
            onBack = navigator::back,
            onAnswer = { navigator.open(ProfileFormKey(id = null, isOnboarding = true)) },
        )
    }
}

/** Back from the new profile then leads through the settings, as for each other profile. */
internal fun Navigator.leaveOnboarding() {
    repeat(OnboardingStep.entries.size) { back() }
    open(SettingsKey)
}
