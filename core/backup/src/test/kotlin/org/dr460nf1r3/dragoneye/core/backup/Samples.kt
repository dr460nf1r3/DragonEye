package org.dr460nf1r3.dragoneye.core.backup

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.SilenceRules
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess

/** Each field has another value than the default, so a lost one changes the result. */
internal val FULL_PROFILE: Profile =
    Profile(
        id = ProfileId("work"),
        name = "Work",
        login = LoginMethod.Password,
        grafanaUrl = "https://grafana.work.example",
        prometheusUid = "metrics",
        alertmanagerUid = "alerts",
        relayUrl = "https://relay.work.example",
        areUserCertificatesTrusted = true,
        silenceRules = SilenceRules(acknowledgementMinutes = 45, confirmationLimit = 3),
        lokiUid = "logs",
        isLokiDeclined = true,
        feedHosts = setOf("news.work.example"),
    )

/** Two profiles, of which the second one is active and has a login. */
internal fun filledPhone(): MemoryPhone =
    MemoryPhone(listOf(SAMPLE_PROFILE, FULL_PROFILE)).apply {
        list = list.copy(active = FULL_PROFILE.id)
        sessions[FULL_PROFILE.id] = "token-of-work"
        queries[FULL_PROFILE.id] = "node_load1"
        queries[SAMPLE_PROFILE.id] = "up"
        settings["appearance"] = "light"
        settings["app-lock"] = "off"
    }

internal suspend fun AppBackups.opened(
    file: ByteArray,
    password: String? = null,
): Backup = (open(file, password) as OpenedBackup.Ready).backup

/** The backup of a phone, read by another one. */
internal suspend fun MemoryPhone.backupOf(source: MemoryPhone): Backup =
    backups().opened(source.backups().create(password = null).expectSuccess())
