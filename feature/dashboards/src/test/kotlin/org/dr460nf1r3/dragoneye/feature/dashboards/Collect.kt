package org.dr460nf1r3.dragoneye.feature.dashboards

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import kotlin.time.Duration.Companion.seconds

/** Collects like a screen, which only does it while it is [visible]. */
internal fun TestScope.show(
    state: Flow<Any>,
    visible: Flow<Boolean> = MutableStateFlow(true),
) {
    backgroundScope.launch { visible.collectLatest { isVisible -> if (isVisible) state.collect {} } }
    settle()
}

/** Long enough for each delay that waits for the end of a gesture. A snapshot has a clock that never ends. */
internal fun TestScope.settle() {
    advanceTimeBy(1.seconds)
    runCurrent()
}

/** Opens the dashboard and shows it like a screen. */
context(test: TestScope)
internal fun ScreenEnvironment.open(
    saved: SavedStateHandle = SavedStateHandle(),
    start: DashboardStart = DashboardStart(),
): DashboardViewModel = dashboard(saved, start).also { test.show(it.state) }
