package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/**
 * The addresses and the data sources of one stack. It never has a password or a token. A feature is
 * hidden when its data source or URL is null.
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
)
