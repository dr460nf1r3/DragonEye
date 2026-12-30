package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.settings.R

/** The choice of the active profile for a top bar, or null if there is no other profile. */
@Composable
fun profileSelector(viewModel: ProfileSelectorViewModel = hiltViewModel()): BarMenu? {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val active = profiles.find { it.isActive }
    if (active == null || profiles.size < 2) return null
    val entries =
        profiles.map { profile ->
            Menu.Entry(
                label = profile.name,
                onClick = { viewModel.choose(profile) },
                isChosen = profile.isActive,
                detail = profile.session.description(),
            )
        }
    return BarMenu(
        text = active.name,
        clickLabel = stringResource(R.string.settings_switch_profile),
        menu = Menu(entries),
    )
}
