package org.dr460nf1r3.dragoneye.link

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.dashboard.links.SharedLink
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** Asks for the profile of a shared link, or says why the app does not open it. */
@Composable
internal fun SharedLinkSheet(
    link: SharedLink,
    onOpen: (SharedLink.ToDashboard, Profile) -> Unit,
    onAddProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose ->
        SharedLinkPage(link = link, onOpen = onOpen, onAddProfile = onAddProfile, onClose = onClose)
    }
}

@Composable
internal fun SharedLinkPage(
    link: SharedLink,
    onOpen: (SharedLink.ToDashboard, Profile) -> Unit,
    onAddProfile: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (link) {
        is SharedLink.ToDashboard -> {
            ProfileChoice(link = link, onChoose = { onOpen(link, it) }, onClose = onClose, modifier = modifier)
        }

        SharedLink.OtherServer -> {
            ChoiceForm(
                title = stringResource(R.string.app_shared_no_profile),
                onClose = onClose,
                explanation = stringResource(R.string.app_shared_no_profile_hint),
                modifier = modifier,
            ) {
                MainButton(stringResource(R.string.app_shared_add), onAddProfile)
            }
        }

        SharedLink.Short -> {
            RefusedLink(R.string.app_shared_short, onClose, modifier)
        }

        SharedLink.OtherPage -> {
            RefusedLink(R.string.app_shared_other_page, onClose, modifier)
        }

        SharedLink.Missing -> {
            RefusedLink(R.string.app_shared_missing, onClose, modifier)
        }
    }
}

@Composable
private fun RefusedLink(
    @StringRes reason: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.app_shared_refused),
        onClose = onClose,
        explanation = stringResource(reason),
        modifier = modifier,
    ) {}
}

@Composable
private fun ProfileChoice(
    link: SharedLink.ToDashboard,
    onChoose: (Profile) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoicePage(
        title = stringResource(R.string.app_shared_choose),
        onClose = onClose,
        explanation = stringResource(R.string.app_shared_choose_hint),
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(link.profiles, key = { _, profile -> profile.id.value }) { index, profile ->
                ListRow(
                    onClick = { onChoose(profile) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = link.profiles.size),
                ) {
                    Text(profile.name)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SharedLinkPagePreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        SharedLinkPage(link = SharedLink.OtherServer, onOpen = { _, _ -> }, onAddProfile = {}, onClose = {})
    }
}
