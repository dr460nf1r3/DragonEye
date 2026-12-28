package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Says above the screens in [content] that data of an ended user [isLeft] on the phone. It is not on a screen,
 * because the sign-out can close the screen that caused it.
 */
@Composable
internal fun DataLeftNotice(
    isLeft: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val edges = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Surface(modifier) {
        Column {
            if (isLeft) {
                NoticeCard(
                    severity = Severity.WARNING,
                    title = stringResource(R.string.app_data_left),
                    explanation = stringResource(R.string.app_data_left_hint),
                    modifier = Modifier.windowInsetsPadding(edges).padding(MaterialTheme.spacing.cardPadding),
                )
            }
            Box(if (isLeft) Modifier.weight(1f).consumeWindowInsets(top) else Modifier.weight(1f)) { content() }
        }
    }
}
