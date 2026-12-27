package org.dr460nf1r3.dragoneye.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private val MARK = 128.dp
private val ICON = 56.dp

@Composable
internal fun LockScreen(
    problem: UnlockResult?,
    onUnlock: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap, Alignment.CenterVertically),
            modifier =
                Modifier
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(MaterialTheme.spacing.sheetMargin),
        ) {
            LockMark()
            Text(
                text = stringResource(R.string.app_locked),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
            )
            Text(
                text = problem.explanation(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Button(onClick = onUnlock, modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight)) {
                Text(stringResource(R.string.app_unlock), style = MaterialTheme.typography.labelLargeEmphasized)
            }
            if (problem is UnlockResult.NoScreenLock) {
                OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.app_security_settings)) }
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun UnlockResult?.explanation(): String =
    when (this) {
        null, UnlockResult.Unlocked, UnlockResult.Dismissed, UnlockResult.NoPrompt -> {
            stringResource(R.string.app_locked_hint)
        }

        UnlockResult.NoScreenLock -> {
            stringResource(R.string.app_no_screen_lock)
        }

        is UnlockResult.Failed -> {
            message
        }
    }

@Composable
private fun LockMark(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialShapes.Cookie9Sided.toShape(),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier.size(MARK),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(Icons.drawable.ui_lock), contentDescription = null, modifier = Modifier.size(ICON))
        }
    }
}

@PreviewLightDark
@Composable
private fun LockScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        LockScreen(problem = null, onUnlock = {}, onOpenSettings = {})
    }
}
