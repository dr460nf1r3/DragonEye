package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge

@Composable
internal fun SnapshotNotice(
    age: SnapshotAge,
    modifier: Modifier = Modifier,
) {
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(R.string.dashboards_snapshot),
        explanation = stringResource(R.string.dashboards_snapshot_age, age.text()),
        modifier = modifier,
    )
}
