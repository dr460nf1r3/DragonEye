package org.dr460nf1r3.dragoneye.core.assistant

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.dr460nf1r3.dragoneye.core.alerts.AlertmanagerStatus
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.HistoryPage
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.engine.SuggestionWrites
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolResult
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionServices
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.Toolbox
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.GrafanaHealth
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.health.StackHealth
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertHistory
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationEditor
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAnnotationSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceUnlock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeFreeQueries
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePanelReader
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrometheusHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakePromqlCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRuleSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.FakeStackHealthSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTargetSource
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.ZoneId

internal const val DISK_SILENCE =
    """{"kind": "CREATE", "matchers": ["alertname=\"DiskFull\""], "minutes": 60, "comment": "Waiting for a disk"}"""

/** The assistant with fakes at its borders. The clock stands at NOW, and the zone is one hour before UTC. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class AssistantBench(
    private val test: TestScope,
    profile: Profile = PROFILE,
) {
    val clock = FakeClock(NOW)
    val alerts = FakeAlertSource()
    val history = FakeAlertHistory { Outcome.Success(HistoryPage(emptyList(), next = null)) }
    val silences = FakeSilenceControl()
    val heldSilences = HeldSilenceControl(silences)
    val viewer = ConsoleViewer()
    val metrics = FakePromqlCatalog()
    val logs = FakeLogSource()
    val rules = FakeRuleSource()
    val targets = FakeTargetSource()
    val catalog = FakeDashboardCatalog()
    val panels = FakePanelReader()
    val annotations = FakeAnnotationSource()
    val editor = FakeAnnotationEditor()
    val freeQueries = FakeFreeQueries()
    val queries = FakeQueryLogStore()
    val notifications = FakeNotificationStore()
    val appLock = FakeAppLockSettings()
    val unlock = FakeDeviceUnlock()
    val health = FakeStackHealthSource(healthy())
    val model = ScriptedModel()
    val settings = StoredSettings()
    val chats = HeldChatStore()
    val profiles = FakeProfileStore(profile)
    val sessions = FakeSessions()

    /** How often the phone registered again. */
    var registrations = 0
        private set

    private val moments = Moments(clock) { ZoneId.of("Europe/Berlin") }
    private val sources =
        StackSources(
            alerts = StackSources.Alerts(alerts, history, silences),
            queries =
                StackSources
                    .Queries(
                        console = Console(viewer),
                        metrics = metrics,
                        logs = logs,
                        rules = rules,
                        targets = targets,
                    ),
            dashboards =
                StackSources.Dashboards(
                    catalog = catalog,
                    panels = panels,
                    annotations = annotations,
                    freeQueries = freeQueries,
                ),
            health = health,
        )
    val silenceChanges = SilenceChanges()
    private val services =
        ActionServices(
            silences =
                ActionServices.Silences(
                    source = alerts,
                    control = heldSilences,
                    remote = RemoteControl(alerts, heldSilences, ConfirmationGuard(appLock, unlock)),
                    changes = silenceChanges,
                    creator = { Outcome.Success("dragon") },
                ),
            dashboards = ActionServices.Dashboards(catalog, annotations, editor),
            queries = queries,
            notifications = ActionServices.Notifications(notifications) { registrations++ },
        )
    private val actions = SuggestedActions(services, moments)
    val toolbox =
        Toolbox(
            sources = sources,
            services = services,
            actions = actions,
            drafts = SilenceDrafts(clock),
            moments = moments,
        )
    private val chatServices =
        ChatServices(
            own = profiles.own(sessions),
            models = model,
            settings = settings,
            chats = chats,
            open = OpenChats(),
            threads = CalculationThreads(StandardTestDispatcher(test.testScheduler)),
        )
    val engine = engineIn(test.backgroundScope)

    /** The forms behind the suggestions. */
    val forms = SuggestionWrites(chatServices, test.backgroundScope)

    val chat: Chat get() = checkNotNull(engine.state.value.chat)
    val chatId: ChatId get() = chat.id
    val turn: ChatTurn get() = chat.turns.last()
    val suggestion: Suggestion get() = turn.suggestions.last()

    fun engineIn(scope: CoroutineScope) =
        ChatEngine(
            services = chatServices,
            toolbox = toolbox,
            actions = actions,
            moments = moments,
            scope = scope,
            writes = test.backgroundScope,
        )

    fun allow(access: Access) {
        settings.choices.value = mapOf(PROFILE.id to AssistantChoice(CONNECTION.id, access))
    }

    fun ask(
        question: String = "What is wrong?",
        context: ScreenContext = ScreenContext.Nothing,
    ) = run { ask(question, context) }

    /** The model asks for one tool that suggests something. */
    fun suggest(
        tool: ToolName,
        input: String,
    ): Suggestion {
        model.calls(call(tool, input))
        ask()
        return suggestion
    }

    /** Does what the user does on the screen and waits for its result. */
    fun run(act: ChatEngine.() -> Unit) {
        engine.act()
        test.runCurrent()
    }

    fun confirm() = run { suggestions.confirm(chatId, suggestion.id) }

    fun confirmMany() = run { suggestions.confirmMany(chatId, suggestion.id) }

    fun check() = run { suggestions.check(chatId, suggestion.id) }

    fun undo(id: SuggestionId = suggestion.id) = run { suggestions.undo(chatId, id) }

    suspend fun read(
        tool: ToolName,
        input: String = "{}",
        profile: Profile = PROFILE,
    ): ToolResult = toolbox.read(profile, ToolCall(id = "1", name = tool.text, input = input))

    private fun healthy(): StackHealth {
        val source = FakePrometheusHealthSource()
        return StackHealth(
            grafana = Reading.Known(GrafanaHealth(version = "13.4.0", isDatabaseWorking = true)),
            prometheus = source.health,
            alertmanager =
                StackHealth.AlertmanagerHealth(
                    status = Reading.Known(ALERTMANAGER),
                    metrics = AlertmanagerMetrics(Reading.NotAvailable, Reading.NotAvailable),
                ),
            relay = Reading.NotConfigured,
        )
    }

    private companion object {
        val ALERTMANAGER =
            AlertmanagerStatus(
                version = "0.35.1",
                startedAt = NOW - HOUR,
                cluster = AlertmanagerStatus.Cluster(AlertmanagerStatus.State.DISABLED, peers = emptyList()),
            )
    }
}

/** Why the model got an error for a tool that suggests something. */
internal fun AssistantBench.failureOf(
    tool: ToolName,
    input: String,
): String {
    model.calls(call(tool, input))
    ask()
    check(turn.suggestions.isEmpty()) { "There is a suggestion for $input" }
    return (turn.steps.single().state as StepState.Failed).message
}

/** The model suggests an annotation. The only dashboard has one panel. */
internal fun AssistantBench.annotate(input: String): Suggestion {
    catalog.dashboards += dashboard(panel("cpu"))
    return suggest(ToolName.SUGGEST_ANNOTATION, input)
}
