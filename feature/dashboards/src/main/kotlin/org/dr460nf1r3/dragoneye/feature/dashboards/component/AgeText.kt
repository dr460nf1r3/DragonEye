package org.dr460nf1r3.dragoneye.feature.dashboards.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge

/** For example "2 hours ago". */
@Composable
@ReadOnlyComposable
internal fun SnapshotAge.text(): String = timeText().age(takenAt, now)
