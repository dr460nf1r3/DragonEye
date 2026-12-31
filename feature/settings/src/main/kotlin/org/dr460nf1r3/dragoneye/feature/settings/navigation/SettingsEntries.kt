package org.dr460nf1r3.dragoneye.feature.settings.navigation

import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.settings.form.ProfileFormRoute
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.OnboardingStep
import org.dr460nf1r3.dragoneye.feature.settings.overview.SettingsRoute
import org.dr460nf1r3.dragoneye.feature.settings.profile.ProfileRoute

private const val SCENE = "settings"

/**
 * The [login] belongs to the activity, because the activity gets the redirect of the browser. The [assistant] is the
 * section of another feature in the overview.
 */
fun EntryProviderScope<NavKey>.settingsEntries(
    navigator: Navigator,
    login: LoginViewModel,
    onOpenNotifications: () -> Unit,
    assistant: @Composable () -> Unit,
) {
    onboardingEntries(navigator)
    entry<SettingsKey>(metadata = LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE)) {
        SettingsRoute(
            onBack = navigator::back,
            onOpenProfile = { id -> navigator.open(ProfileKey(id.value)) },
            onAddProfile = { navigator.open(ProfileFormKey(id = null)) },
            onOpenNotifications = onOpenNotifications,
            content = assistant,
        )
    }
    entry<ProfileKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        val state by login.state.collectAsStateWithLifecycle()
        ProfileRoute(
            id = key.id,
            login = state,
            onSignIn = login::start,
            onSubmit = login::signIn,
            onConsumeLogin = login::consumeEnd,
            onEdit = { navigator.open(ProfileFormKey(key.id)) },
            onBack = navigator::back,
        )
    }
    entry<ProfileFormKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        ProfileFormRoute(
            id = key.id,
            onBack = navigator::back,
            onAdd = { profile ->
                if (key.isOnboarding) navigator.leaveOnboarding() else navigator.back()
                navigator.open(ProfileKey(profile.id.value))
                login.start(profile)
            },
            step = OnboardingStep.PROFILE.takeIf { key.isOnboarding },
        )
    }
}
