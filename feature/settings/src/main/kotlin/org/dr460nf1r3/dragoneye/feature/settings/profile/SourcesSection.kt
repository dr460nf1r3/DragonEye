package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.overview.Choice
import org.dr460nf1r3.dragoneye.feature.settings.overview.Choices
import org.dr460nf1r3.dragoneye.feature.settings.overview.Options

@Composable
internal fun SourcesSection(
    sources: SourcesState,
    profile: Profile,
    onChoosePrometheus: (String) -> Unit,
    onChooseAlertmanager: (String?) -> Unit,
    onReload: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (sources) {
        SourcesState.SignedOut -> {
            Text(text = stringResource(R.string.settings_sources_signed_out), modifier = modifier)
        }

        SourcesState.Loading -> {
            LinearWavyProgressIndicator(modifier.fillMaxWidth())
        }

        is SourcesState.Failed -> {
            ErrorCard(error = sources.error, onRetry = onReload, onSignIn = onSignIn, modifier = modifier)
        }

        is SourcesState.Loaded -> {
            Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) {
                PrometheusChoice(sources, profile.prometheusUid, onChoosePrometheus)
                AlertmanagerChoice(sources, profile.alertmanagerUid, onChooseAlertmanager)
            }
        }
    }
}

@Composable
private fun PrometheusChoice(
    sources: SourcesState.Loaded,
    chosen: String,
    onChoose: (String) -> Unit,
) {
    Section(stringResource(R.string.settings_prometheus)) {
        if (sources.prometheus.isEmpty()) {
            NoticeCard(
                severity = Severity.WARNING,
                title = stringResource(R.string.settings_no_prometheus),
                explanation = stringResource(R.string.settings_no_prometheus_hint),
            )
        } else {
            Choices(
                options = Options(sources.prometheus.map { Choice(value = it.uid, name = it.name) }, chosen),
                onChoose = onChoose,
            )
        }
    }
}

@Composable
private fun AlertmanagerChoice(
    sources: SourcesState.Loaded,
    chosen: String?,
    onChoose: (String?) -> Unit,
) {
    Section(stringResource(R.string.settings_alertmanager)) {
        val none = Choice<String?>(value = null, name = stringResource(R.string.settings_no_alertmanager))
        Choices(
            options =
                Options(
                    choices = sources.alertmanager.map { Choice<String?>(value = it.uid, name = it.name) } + none,
                    chosen = chosen,
                ),
            onChoose = onChoose,
        )
    }
}
