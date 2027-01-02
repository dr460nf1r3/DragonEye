package org.dr460nf1r3.dragoneye.feature.assistant.investigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatLinks
import org.dr460nf1r3.dragoneye.feature.assistant.chat.actions

@Composable
internal fun InvestigationRoute(
    group: String,
    links: ChatLinks,
    alerts: InvestigatedAlerts,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InvestigationViewModel =
        hiltViewModel<InvestigationViewModel, InvestigationViewModel.Factory> { it.create(group) },
) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    val session = viewModel.session
    val chat = (page as? InvestigationPage.Shown)?.run { chat.chat }
    val actions = remember(session, links, chat) { session.actions(links, chat) }
    InvestigationScreen(
        page = page,
        draft = session.questions.draft,
        actions = actions,
        alerts = alerts,
        onBack = onBack,
        modifier = modifier,
    )
}
