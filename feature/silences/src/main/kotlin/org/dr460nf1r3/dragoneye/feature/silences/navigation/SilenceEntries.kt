package org.dr460nf1r3.dragoneye.feature.silences.navigation

import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.LIST_SCREEN
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.form.SilenceFormRoute
import org.dr460nf1r3.dragoneye.feature.silences.list.SilenceListRoute
import org.dr460nf1r3.dragoneye.feature.silences.template.SilenceTemplateRoute

private const val SCENE = "silences"

/** [onOpenAlert] opens an alert that a silence matches. */
fun EntryProviderScope<NavKey>.silenceEntries(
    navigator: Navigator,
    common: CommonLinks,
    onOpenAlert: (Fingerprint) -> Unit,
) {
    entry<SilenceListKey>(
        metadata =
            LIST_SCREEN + ListDetailSceneStrategy.listPane(sceneKey = SCENE, detailPlaceholder = { ChooseSilence() }),
    ) {
        SilenceListRoute(
            onOpen = { id -> navigator.open(SilenceFormKey(silence = id.value)) },
            onCreate = { template -> navigator.open(SilenceFormKey(template = template)) },
            onSaveTemplate = { template -> navigator.open(SilenceTemplateKey(template)) },
            onEditTemplate = { template -> navigator.open(SilenceTemplateKey(template, changed = template.name)) },
            common = common,
            onBack = navigator::back,
        )
    }
    entry<SilenceFormKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        SilenceFormRoute(
            key = key,
            onBack = navigator::back,
            onSignIn = common.onSignIn,
            onOpenAlert = onOpenAlert,
            onSaveTemplate = { template -> navigator.open(SilenceTemplateKey(template)) },
        )
    }
    entry<SilenceTemplateKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = SCENE)) { key ->
        SilenceTemplateRoute(key = key, onBack = navigator::back, onSignIn = common.onSignIn)
    }
}

@Composable
private fun ChooseSilence() {
    Surface {
        EmptyState(
            title = stringResource(R.string.silences_choose),
            explanation = stringResource(R.string.silences_choose_hint),
        )
    }
}
