package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val STATES = listOf("Firing 3", "Pending 1", "Recording 12", "With errors 1", "Inactive 48")
private val FACTS = mapOf("File" to "/etc/prometheus/node.rules.yml", "Interval" to "1 minute")

/** All parts of a layout on one screen, for the preview and the screenshots. */
@Composable
internal fun LayoutSample(
    hasPane: Boolean,
    modifier: Modifier = Modifier,
) {
    val behavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        topBar = {
            ScreenTopBar(title = "Rules", scrollBehavior = behavior, subtitle = "home", onBack = {}) {
                OverflowMenu(Menu())
            }
        },
        modifier = modifier,
    ) { insets ->
        val detail: @Composable () -> Unit = {
            ChoiceForm("HostDown", onClose = null) { Section("Labels") { SampleChips() } }
        }
        ListWithDetail(insets, detail.takeIf { hasPane }) { listInsets ->
            val segment = ListItemDefaults.SegmentedGap
            val heading = Modifier.headingItem(isFirst = false)
            RefreshList(isRefreshing = false, onRefresh = {}, insets = listInsets) {
                item { ErrorCard(error = StackError.Unreachable, onRetry = {}, onSignIn = {}) }
                item { SectionHeading("Filter", heading) }
                item { SampleChips() }
                item { SectionHeading("Rules", heading) }
                rows(Modifier.gapAbove(1, segment))
                item { SectionHeading("Details", heading) }
                item { SampleFacts() }
            }
        }
    }
}

private fun LazyListScope.rows(below: Modifier) {
    items(2) { index ->
        ListRow(
            onClick = {},
            shapes = ListItemDefaults.segmentedShapes(index = index, count = 2),
            supportingContent = { Text("node.rules") },
            modifier = if (index == 0) Modifier else below,
        ) {
            Text("HostDown")
        }
    }
}

@Composable
private fun SampleChips() {
    ChipRow {
        STATES.forEachIndexed { index, state ->
            FilterChip(selected = index == 0, onClick = {}, label = { Text(state) })
        }
    }
}

@Composable
internal fun SampleFacts(modifier: Modifier = Modifier) {
    Card(modifier) {
        Section("Group", Modifier.padding(MaterialTheme.spacing.cardPadding)) {
            FACTS.forEach { (name, value) -> Fact(name, value) }
            FACTS.forEach { (name, value) -> FactRow(name) { Text(value) } }
            OutlinedTextField(
                state = rememberTextFieldState("node"),
                label = { Text("Label") },
                modifier = Modifier.fillMaxWidth(),
            )
            ConnectedChoice(options = STATES, chosen = STATES.first(), onChoose = {}) { it }
            ScrollingChipRow(contentPadding = PaddingValues()) {
                items(STATES.size) { AssistChip(onClick = {}, label = { Text(STATES[it]) }) }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LayoutSamplePreview() {
    DragonEyeTheme(isMotionRemoved = false) { LayoutSample(hasPane = false) }
}
