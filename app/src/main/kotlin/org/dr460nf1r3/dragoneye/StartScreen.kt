package org.dr460nf1r3.dragoneye

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

@Composable
fun StartScreen(modifier: Modifier = Modifier) {
    Scaffold(modifier = modifier) { insets ->
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(insets),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmallEmphasized,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun StartScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) { StartScreen() }
}
