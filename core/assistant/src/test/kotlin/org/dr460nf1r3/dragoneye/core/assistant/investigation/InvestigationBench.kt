package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.CONNECTION
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.PROFILE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.call
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
import org.dr460nf1r3.dragoneye.core.assistant.finished
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.dr460nf1r3.dragoneye.core.assistant.model.ToolCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ShownInvestigations
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.testing.fakes.FakeInvestigationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.startSession
import java.util.Locale

internal const val FULL_DISK = "The disk of web-1 is full."
internal val GROUP = NotificationKey("node")

// The user looks at another profile than the one of the investigation.
private val OTHER = PROFILE.copy(id = ProfileId("active"), grafanaUrl = "https://active.example.org")

/** An investigation of one alert that waits. */
internal class InvestigationBench(
    test: TestScope,
    active: Profile = OTHER,
) {
    val assistant = AssistantBench(test, active)
    val model = assistant.model
    val store = FakeInvestigationStore(assistant.profiles)
    val display = FakeNotificationDisplay()
    val disk = alert("DiskFull")
    private val shown =
        ShownNotifications(
            store = assistant.notifications,
            display = display,
            profiles = assistant.profiles,
            isSignedIn = { assistant.sessions.loginNames(it).first() != null },
        )
    val investigator =
        Investigator(
            services =
                InvestigationServices(
                    profiles = assistant.profiles,
                    owners = FakeProfileOwners(assistant.sessions, assistant.profiles),
                    models = model,
                    settings = assistant.settings,
                    chats = assistant.chats,
                    threads = CalculationThreads(StandardTestDispatcher(test.testScheduler)),
                ),
            toolbox = assistant.toolbox,
            source = assistant.alerts,
            states = ShownInvestigations(store, shown),
            moments = assistant.moments,
        ) { Locale.GERMAN }

    /** Call it first. */
    suspend fun queue() {
        assistant.profiles.save(PROFILE)
        assistant.sessions.startSession(PROFILE.id, "dragon")
        assistant.alerts.alerts += disk
        allow(Access.SUGGEST_CHANGES)
        write(Investigation(alerts = listOf(disk), queuedAt = NOW))
    }

    fun allow(
        access: Access,
        investigation: InvestigationChoice = InvestigationChoice(isOn = true),
    ) {
        assistant.settings.choices.value =
            mapOf(PROFILE.id to AssistantChoice(CONNECTION.id, access, investigation = investigation))
    }

    suspend fun write(investigation: Investigation) {
        store.updateState(PROFILE.id) { it.copy(groups = mapOf(GROUP to investigation)) }
    }

    suspend fun run(
        isLastAttempt: Boolean = false,
        profile: Profile = PROFILE,
    ) = investigator.investigate(profile, GROUP, isLastAttempt)

    /** The model gives the verdict and then the [answer]. */
    fun judges(
        vararg calls: ToolCall = arrayOf(verdict()),
        answer: String = "Delete old files.",
    ) {
        model.answers(finished("", *calls))
        model.answers(finished(answer))
    }

    suspend fun investigation(): Investigation? =
        store
            .state(PROFILE.id)
            .first()
            .groups[GROUP]

    suspend fun state(): InvestigationState? = investigation()?.state

    suspend fun chats(): List<Chat> = assistant.chats.chats(PROFILE.id).first()

    /** The lines of the notification, and null for each time that the app removed it. */
    fun lines(): List<InvestigationState?> = display.investigations.map { (_, state) -> state }
}

internal fun verdict(
    advice: String = "STEP_IN",
    reason: String = FULL_DISK,
    id: String = "verdict",
): ToolCall = call(ToolName.GIVE_VERDICT, """{"verdict": "$advice", "reason": "$reason"}""", id)

internal val ModelRequest.toolNames: List<String> get() = tools.map { it.name }
