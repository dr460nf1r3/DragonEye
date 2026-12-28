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
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.choice.Choice
import org.dr460nf1r3.dragoneye.core.ui.choice.Choices
import org.dr460nf1r3.dragoneye.core.ui.choice.Options
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun SourcesSection(
    sources: SourcesState,
    profile: Profile,
    onChoosePrometheus: (String) -> Unit,
    onChooseAlertmanager: (String?) -> Unit,
    onChooseLoki: (String?) -> Unit,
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
            val none = stringResource(R.string.settings_no_source)
            Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.sectionGap)) {
                PrometheusChoice(sources, profile.prometheusUid, onChoosePrometheus)
                OptionalChoice(
                    title = stringResource(R.string.settings_alertmanager),
                    options = sources.alertmanager.orNone(profile.alertmanagerUid, none),
                    onChoose = onChooseAlertmanager,
                )
                OptionalChoice(
                    title = stringResource(R.string.settings_loki),
                    options = sources.loki.orNone(profile.lokiUid, none),
                    onChoose = onChooseLoki,
                )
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
private fun OptionalChoice(
    title: String,
    options: Options<String?>,
    onChoose: (String?) -> Unit,
) {
    Section(title) { Choices(options, onChoose) }
}

// The last choice is to have no such data source. The screen of the feature then says what the profile needs.
private fun List<DataSource>.orNone(
    chosen: String?,
    none: String,
): Options<String?> =
    Options(
        choices =
            map { Choice<String?>(value = it.uid, name = it.name) } + Choice<String?>(value = null, name = none),
        chosen = chosen,
    )
