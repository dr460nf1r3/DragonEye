package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxyAlertSource
import org.dr460nf1r3.dragoneye.data.alertmanager.ProxySilenceControl
import org.dr460nf1r3.dragoneye.data.grafana.GrafanaFreeQueries
import org.dr460nf1r3.dragoneye.data.loki.ProxyLogSource
import org.dr460nf1r3.dragoneye.data.prometheus.ProxyPromqlCatalog
import org.dr460nf1r3.dragoneye.data.prometheus.ProxyTargetSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationEditor
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import java.time.Clock
import java.time.ZoneOffset

/** The tools and the chat of the assistant on the real stack. The alerts and the silences have the login of [http]. */
internal class WiredAssistant(
    app: WiredApp,
    http: AuthenticatedHttp,
) {
    private val threads = ParserThreads()
    private val moments = Moments(Clock.systemUTC()) { ZoneOffset.UTC }
    private val alerts = ProxyAlertSource(http, threads)
    val silences = ProxySilenceControl(http, threads)
    private val sources =
        StackSources(
            alerts = StackSources.Alerts(alerts, NO_HISTORY, silences),
            queries =
                StackSources.Queries(
                    console = Console(app.viewer),
                    metrics = ProxyPromqlCatalog(http, threads),
                    logs = ProxyLogSource(http, StackStream(), threads),
                    rules = app.rules,
                    targets = ProxyTargetSource(http, threads),
                ),
            dashboards =
                StackSources.Dashboards(
                    catalog = app.catalog,
                    panels = app.reader,
                    annotations = app.annotations,
                    freeQueries = GrafanaFreeQueries(http, threads),
                ),
            health = NO_HEALTH,
        )
    private val services =
        ActionServices(
            silences =
                ActionServices.Silences(
                    source = alerts,
                    control = silences,
                    remote = RemoteControl(alerts, silences),
                    changes = SilenceChanges(),
                    creator = { Outcome.Success("test") },
                ),
            dashboards = ActionServices.Dashboards(app.catalog, app.annotations, FakeAnnotationEditor()),
            queries = FakeQueryLogStore(),
            notifications = ActionServices.Notifications(FakeNotificationStore()) {},
        )
    private val actions = SuggestedActions(services, moments)
    val toolbox =
        Toolbox(
            sources = sources,
            services = services,
            actions = actions,
            drafts = SilenceDrafts(Clock.systemUTC()),
            moments = moments,
        )

    fun chat(
        services: ChatServices,
        scope: CoroutineScope,
    ) = ChatEngine(
        services = services,
        toolbox = toolbox,
        actions = actions,
        moments = moments,
        scope = scope,
        writes = scope,
    )

    private companion object {
        val NO_HISTORY = FakeAlertHistory { Outcome.Success(HistoryPage(emptyList(), next = null)) }
        val NO_HEALTH =
            object : StackHealthSource {
                override suspend fun read(profile: Profile): StackHealth =
                    error("This suite does not ask for the health")
            }
    }
}
