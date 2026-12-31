package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.overview.ProfileSummary

/** The choice of the active profile for a top bar, or null if there is no other profile. */
@Composable
fun profileSelector(viewModel: ProfileSelectorViewModel = hiltViewModel()): BarMenu? {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val active = profiles.find { it.isActive }
    if (active == null || profiles.size < 2) return null
    return selectorOf(active.name, Menu(profiles.map { it.entry(isChosen = it.isActive) { viewModel.choose(it) } }))
}

/**
 * The same for the alert list, which can also show all profiles together. The shell closes the list when another
 * profile becomes the active one, so [onOpen] opens the one of the chosen profile.
 */
@Composable
fun alertProfileSelector(
    onOpen: (ProfileId) -> Unit,
    viewModel: ProfileSelectorViewModel = hiltViewModel(),
): BarMenu? {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val isTogether by viewModel.together.collectAsStateWithLifecycle()
    val active = profiles.find { it.isActive }
    if (active == null || profiles.size < 2) return null
    val all =
        Menu.Entry(
            label = stringResource(R.string.settings_all_profiles),
            onClick = viewModel::showAll,
            isChosen = isTogether,
        )
    val single =
        profiles.map { profile ->
            profile.entry(isChosen = profile.isActive && !isTogether) {
                viewModel.showOnly(profile)
                onOpen(profile.id)
            }
        }
    return selectorOf(
        if (isTogether) stringResource(R.string.settings_all) else active.name,
        Menu(listOf(all) + single),
    )
}

@Composable
@ReadOnlyComposable
private fun selectorOf(
    text: String,
    menu: Menu,
) = BarMenu(text = text, clickLabel = stringResource(R.string.settings_switch_profile), menu = menu)

@Composable
@ReadOnlyComposable
private fun ProfileSummary.entry(
    isChosen: Boolean,
    onChoose: () -> Unit,
) = Menu.Entry(label = name, onClick = onChoose, isChosen = isChosen, detail = session.description())
