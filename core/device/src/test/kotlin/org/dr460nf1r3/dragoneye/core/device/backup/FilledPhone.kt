package org.dr460nf1r3.dragoneye.core.device.backup

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.model.ThemeMode
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.notify.SilenceRule
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.update.UpdateChoice
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import java.time.Instant
import java.time.LocalTime

private val NOW: Instant = Instant.parse("2026-12-27T14:30:00Z")
private const val RELAY = "https://relay.example.org"

internal val HOME: Profile = SAMPLE_PROFILE.copy(relayUrl = RELAY)
internal val WORK: Profile =
    SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work", login = LoginMethod.Password, alertmanagerUid = "am")
internal val LAB: Profile =
    SAMPLE_PROFILE.copy(id = ProfileId("lab"), name = "Lab", login = LoginMethod.ServiceAccount)

private val REBOOT =
    SilenceTemplate(
        name = "Reboot web-1",
        matchers = listOf(LabelMatcher(name = "instance", value = "web-1")),
        minutes = 30,
        comment = "New kernel",
    )

internal const val MODEL_KEY = "model-secret" // trufflehog:ignore

/** A model with a key and with the certificates of the user. */
internal val MODEL: ModelConnection =
    ModelConnection(
        id = ConnectionId("cloud"),
        format = ApiFormat.ANTHROPIC,
        address = "https://models.example.org",
        model = "small",
        key = ApiKey(MODEL_KEY),
        areUserCertificatesTrusted = true,
    )

private fun session(
    id: String,
    login: String,
    credential: String,
) = """"$id":{"profile":{"id":"$id","name":"Old name","login":$login,"grafanaUrl":"https://grafana.example.org",""" +
    """"prometheusUid":"prometheus","alertmanagerUid":null,"relayUrl":null,"areUserCertificatesTrusted":false},""" +
    """"login":"dragon","displayName":"Dragon","email":null,"credential":$credential}"""

private const val OIDC = """{"type":"oidc","issuer":"https://auth.example.org","clientId":"dragoneye"}"""

/** One session of each login method and the token of a relay, as the vault writes them. */
internal val LOGINS_OF_ALL: String =
    listOf(
        session(
            id = "home",
            login = OIDC,
            credential =
                """{"type":"oidc","client":$OIDC,"bearer":"bearer-secret","refreshToken":"refresh-secret",""" +
                    """"renewAt":"2026-12-27T15:00:00Z"}""",
        ),
        session(
            id = "work",
            login = """{"type":"password"}""",
            credential = """{"type":"password","userName":"dragon","password":"fire-secret"}""",
        ),
        session(
            id = "lab",
            login = """{"type":"serviceAccount"}""",
            credential = """{"type":"serviceAccount","token":"account-secret"}""",
        ),
    ).joinToString(
        prefix = """{"sessions":{""",
        postfix = """},"relays":{"home":{"url":"$RELAY","token":"relay-secret"}}}""",
    )

/** Each setting and each store has another value than the default. */
internal suspend fun BackupPhone.fill(): BackupPhone {
    fillWithTemplates()
    files.alertList.setAllProfiles(true).expectSuccess()
    return this
}

/** Without the choice of the alert list, which came after the templates. */
internal suspend fun BackupPhone.fillWithTemplates(): BackupPhone {
    fillFirstFormat()
    files.templates.update(HOME.id) { it.with(REBOOT) }.expectSuccess()
    return this
}

/** Without what later versions of the app added to the backup. */
internal suspend fun BackupPhone.fillFirstFormat(): BackupPhone {
    saveLogins(LOGINS_OF_ALL)
    listOf(HOME, WORK, LAB).forEach { files.profiles.save(it).expectSuccess() }
    files.profiles.activate(WORK.id).expectSuccess()
    fillSettings()
    files.queryLogs
        .update(HOME.id) { it.withRun(ConsoleQuery("up"), NOW).withSaved("Load", ConsoleQuery("node_load1")) }
        .expectSuccess()
    val selection = VariableSelection(mapOf("host" to VariableValue.Chosen(listOf(VariableOption("web-1", "web-1")))))
    files.choices.write(HOME, "node", selection)
    val notifications =
        files.notifications.updateState(WORK.id) { state ->
            state.copy(
                choice = PushChoice.UNIFIED_PUSH,
                receivers = setOf("phone"),
                matchers = listOf(LabelMatcher(name = "team", value = "a|b", LabelMatcher.Operation.MATCHES)),
                pollingMinutes = 30,
                device = DeviceId.random(),
                relayUrl = RELAY,
            )
        }
    notifications.expectSuccess()
    val offline =
        files.offline.updateState(WORK.id) { state ->
            state.copy(
                interval = RefreshInterval.HOUR,
                isUnmeteredOnly = false,
                isChargingOnly = false,
                hasStars = true,
                lastRun = RefreshRun(NOW, RefreshRun.End.COMPLETE, dashboards = 1),
            )
        }
    offline.expectSuccess()
    return this
}

private suspend fun BackupPhone.fillSettings() {
    files.appearance.replace(Appearance(ThemeColors.BRAND, ThemeMode.DARK)).expectSuccess()
    files.appLock.setEnabled(true)
    files.logSettings.update { LogSettings(isWrapped = false, limit = 1_000) }.expectSuccess()
    files.offline.setEnabled(false).expectSuccess()
    files.updates.update { it.copy(choice = UpdateChoice.ON, checkedAt = NOW) }.expectSuccess()
    val rules =
        files.notifications.updateRules { rules ->
            rules.copy(
                severities = mapOf(AlertSeverity.INFO to SeverityRule(usual = Delivery.SOUND, quiet = Delivery.NONE)),
                quietHours = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(6, 30)),
                silences = SilenceRule(leadMinutes = 30),
            )
        }
    rules.expectSuccess()
}

/**
 * Only a file that has the assistant can give this state. The access comes after the connection, which sets it back.
 */
internal suspend fun BackupPhone.fillAssistant(): BackupPhone {
    with(files.assistant) {
        save(MODEL).expectSuccess()
        save(MODEL.copy(id = ConnectionId("local"), key = null, format = ApiFormat.OPENAI_CHAT)).expectSuccess()
        update(WORK.id) {
            AssistantChoice(connection = MODEL.id, prompt = "Be short.", areChatsKept = false)
        }.expectSuccess()
        update(WORK.id) { it.copy(access = Access.SUGGEST_CHANGES) }.expectSuccess()
    }
    return this
}

/** What the user sees of the phone. Each ID of a profile is the name of the profile, so two phones can be equal. */
internal suspend fun BackupPhone.visible(): Map<String, Any?> {
    val profiles = files.profiles.profiles.first()
    val settings =
        with(files) {
            mapOf(
                "appearance" to appearance.appearance.first(),
                "lock" to appLock.enabled.first(),
                "logs" to logSettings.settings.first(),
                "offline" to offline.enabled.first(),
                "alert list" to alertList.hasAllProfiles.first(),
                "updates" to updates.state.first().choice,
                "rules" to notifications.rules.first(),
                "connections" to assistant.connections.first(),
                "active" to
                    this.profiles.active
                        .first()
                        ?.name,
            )
        }
    return settings + profiles.associate { it.name to visibleOf(it) }
}

private suspend fun BackupPhone.visibleOf(profile: Profile): List<Any?> =
    listOf(
        profile.copy(id = ProfileId("")),
        authentication.sessions.state(profile.id).first(),
        authentication.relayTokens.isSaved(profile).first(),
        files.queryLogs.log(profile.id).first(),
        files.templates.templates(profile.id).first(),
        files.choices.read(profile, "node"),
        files.notifications
            .state(profile.id)
            .first()
            .choices(),
        files.offline
            .state(profile.id)
            .first()
            .choices(),
        files.assistant.choice(profile.id).first(),
    )
