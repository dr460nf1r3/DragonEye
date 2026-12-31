package org.dr460nf1r3.dragoneye.link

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
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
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
    if (link is SharedLink.ToDashboard) {
        ProfileChoice(profiles = link.profiles, onChoose = { onOpen(link, it) }, onClose = onClose, modifier = modifier)
    } else {
        val title = if (link == SharedLink.OtherServer) R.string.app_shared_no_profile else R.string.app_shared_refused
        ChoiceForm(
            title = stringResource(title),
            onClose = onClose,
            explanation = stringResource(link.reason),
            modifier = modifier,
        ) {
            if (link == SharedLink.OtherServer) FirstButton(stringResource(R.string.app_shared_add), onAddProfile)
        }
    }
}

@Composable
private fun ProfileChoice(
    profiles: List<Profile>,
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
            itemsIndexed(profiles, key = { _, profile -> profile.id.value }) { index, profile ->
                ListRow(
                    onClick = { onChoose(profile) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = profiles.size),
                ) {
                    Text(profile.name)
                }
            }
        }
    }
}

private val SharedLink.reason: Int
    get() =
        when (this) {
            SharedLink.OtherServer -> R.string.app_shared_no_profile_hint
            SharedLink.Short -> R.string.app_shared_short
            SharedLink.OtherPage -> R.string.app_shared_other_page
            else -> R.string.app_shared_missing
        }

@PreviewLightDark
@Composable
private fun SharedLinkPagePreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        SharedLinkPage(link = SharedLink.OtherServer, onOpen = { _, _ -> }, onAddProfile = {}, onClose = {})
    }
}
