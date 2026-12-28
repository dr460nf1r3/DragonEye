package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show

internal fun TestScope.openPanel(screens: ScreenEnvironment): FullScreenPanelViewModel {
    val viewModel = screens.panel("cpu")
    show(viewModel.state)
    viewModel.measure(samples = 900, width = 300)
    settle()
    return viewModel
}

context(scope: TestScope)
internal fun FullScreenPanelViewModel.send(vararg actions: AnnotationAction) {
    actions.forEach { action ->
        annotations.handle(action)
        scope.settle()
    }
}
