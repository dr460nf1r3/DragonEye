package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.SilenceRules

/** A new field needs a default, or the app refuses each older file. */
@Serializable
internal data class ProfileEntry(
    val name: String,
    val grafanaUrl: String,
    val relayUrl: String?,
    val login: LoginMethod,
    val areUserCertificatesTrusted: Boolean,
    val prometheusUid: String,
    val alertmanagerUid: String?,
    val lokiUid: String?,
    val isLokiDeclined: Boolean,
    val silenceRules: SilenceRules,
    val feedHosts: Set<String>,
)
