package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The servers that a news panel can ask. The user permits each one in such a panel. */
@Composable
internal fun FeedsSection(
    profile: Profile,
    onForbid: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profile.feedHosts.isNotEmpty()) {
        Section(stringResource(R.string.settings_feeds), modifier) {
            profile.feedHosts.sorted().forEach { host ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(host, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onForbid(host) }) {
                        Icon(
                            painter = painterResource(Icons.drawable.ui_delete),
                            contentDescription = stringResource(R.string.settings_forbid_feed, host),
                        )
                    }
                }
            }
        }
    }
}
