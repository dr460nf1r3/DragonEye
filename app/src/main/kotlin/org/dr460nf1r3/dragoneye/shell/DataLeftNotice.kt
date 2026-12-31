package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard

/**
 * Says above the screens in [content] that data of an ended user [isLeft] on the phone. It is not on a screen,
 * because the sign-out can close the screen that caused it.
 */
@Composable
internal fun DataLeftNotice(
    isLeft: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = BelowNotice(
    notice = if (isLeft) { place -> DataLeft(place) } else null,
    modifier = modifier,
    content = content,
)

@Composable
private fun DataLeft(modifier: Modifier = Modifier) =
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.app_data_left),
        explanation = stringResource(R.string.app_data_left_hint),
        modifier = modifier,
    )
