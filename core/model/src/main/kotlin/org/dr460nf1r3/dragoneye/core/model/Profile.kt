package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/**
 * The addresses and the data sources of one stack. It never has a password or a token. A feature whose data source or
 * URL is null stays visible, and its screen says what the profile needs.
 */
@Serializable
public data class Profile(
    val id: ProfileId,
    val name: String,
    val login: LoginMethod,
    val grafanaUrl: String,
    val prometheusUid: String,
    val alertmanagerUid: String?,
    val relayUrl: String?,
    val areUserCertificatesTrusted: Boolean,
    val silenceRules: SilenceRules = SilenceRules(),
    /** The servers of news feeds that the user permitted. They are not a part of the stack. */
    val feedHosts: Set<String> = emptySet(),
)
