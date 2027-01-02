package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonNull
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.feature.assistant.CLOUD
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationEditor
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChatStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardViewer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeFreeQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeModelClient
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakePromqlCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStackHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTargetSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.ZoneOffset

internal val WORK: Profile = SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work")
internal val USAGE = TokenUsage(input = 100, output = 10)

/** The last event of an answer without a tool. */
internal fun finished(text: String): ModelEvent =
    ModelEvent.Finished(
        answer = ModelMessage.Answer(text, calls = emptyList(), raw = JsonNull),
        isComplete = true,
        usage = USAGE,
    )

/** The view model with its real engine. The model and the stack are fakes, and all work is on the main thread. */
internal class ChatBench {
    val profiles = FakeProfileStore(SAMPLE_PROFILE, WORK)
    val settings = FakeAssistantSettings(CLOUD, LOCAL)
    val chats = FakeChatStore()
    val network = FakeDeviceNetwork()
    val annotations = FakeAnnotationEditor()
    val model = FakeModelClient()

    /** The text of the last request, as the model gets it. */
    val sent: String
        get() {
            val request = model.requests.last()
            return (request.messages.last() as ModelMessage.User).text
        }

    private val clock = FakeClock(NOW)
    private val moments = Moments(clock) { ZoneOffset.UTC }
    private val threads = CalculationThreads(Dispatchers.Main)
    private val services = actionServices()
    private val actions = SuggestedActions(services, moments)
    private val toolbox =
        Toolbox(
            sources = stackSources(),
            services = services,
            actions = actions,
            drafts = SilenceDrafts(clock),
            moments = moments,
        )

    fun viewModel(saved: SavedStateHandle = SavedStateHandle()) = ChatViewModel(parts(), saved)

    fun parts(): ChatParts {
        val own = profiles.own()
        val chatServices =
            ChatServices(
                own = own,
                models = model,
                settings = settings,
                chats = chats,
                open = OpenChats(),
                threads = threads,
            )
        return ChatParts(
            chats = ProfileChats(own, settings, chats),
            network = network,
            threads = threads,
            engines = { scope ->
                ChatEngine(
                    services = chatServices,
                    toolbox = toolbox,
                    actions = actions,
                    moments = moments,
                    scope = scope,
                    writes = CoroutineScope(Dispatchers.Main),
                )
            },
        )
    }

    private fun stackSources(): StackSources {
        val history = FakeAlertHistory { Outcome.Success(HistoryPage(emptyList(), next = null)) }
        return StackSources(
            alerts = StackSources.Alerts(FakeAlertSource(), history, FakeSilenceControl()),
            queries =
                StackSources.Queries(
                    console = Console(FakeDashboardViewer()),
                    metrics = FakePromqlCatalog(),
                    logs = FakeLogSource(),
                    rules = FakeRuleSource(),
                    targets = FakeTargetSource(),
                ),
            dashboards =
                StackSources.Dashboards(
                    catalog = FakeDashboardCatalog(),
                    panels = FakePanelReader(),
                    annotations = FakeAnnotationSource(),
                    freeQueries = FakeFreeQueries(),
                ),
            health = FakeStackHealthSource(unknownHealth()),
        )
    }

    private fun actionServices(): ActionServices {
        val alerts = FakeAlertSource()
        val silences = FakeSilenceControl()
        return ActionServices(
            silences =
                ActionServices.Silences(
                    source = alerts,
                    control = silences,
                    remote = RemoteControl(alerts, silences),
                    changes = SilenceChanges(),
                    creator = { Outcome.Success("dragon") },
                ),
            dashboards =
                ActionServices.Dashboards(FakeDashboardCatalog(), FakeAnnotationSource(), annotations),
            queries = FakeQueryLogStore(),
            notifications = ActionServices.Notifications(FakeNotificationStore()) {},
        )
    }

    private fun unknownHealth(): StackHealth {
        val status: Reading<AlertmanagerStatus> = Reading.NotAvailable
        val metrics = AlertmanagerMetrics(Reading.NotAvailable, Reading.NotAvailable)
        return StackHealth(
            grafana = Reading.NotAvailable,
            prometheus = FakePrometheusHealthSource().health,
            alertmanager = StackHealth.AlertmanagerHealth(status, metrics),
            relay = Reading.NotConfigured,
        )
    }
}
