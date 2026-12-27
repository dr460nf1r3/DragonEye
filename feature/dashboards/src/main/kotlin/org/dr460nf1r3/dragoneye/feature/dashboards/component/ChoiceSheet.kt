package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Opens at its full height, because a choice that is only half visible is easy to miss. */
@Composable
internal fun ChoiceSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        content()
    }
}

/** What a [ChoiceSheet] shows. */
@Composable
internal fun Choice(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val margin = MaterialTheme.spacing.sheetMargin
    VisibleSizes {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
            modifier = modifier.fillMaxWidth().padding(start = margin, end = margin, bottom = margin),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}
