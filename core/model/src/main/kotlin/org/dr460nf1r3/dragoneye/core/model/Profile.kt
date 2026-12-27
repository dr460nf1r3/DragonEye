package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable

/** The addresses and the data sources of one stack. A feature is hidden when its data source or URL is null. */
@Serializable
public data class Profile(
    val id: ProfileId,
    val name: String,
    val issuer: String,
    val clientId: String,
    val grafanaUrl: String,
    val prometheusUid: String,
    val alertmanagerUid: String?,
    val relayUrl: String?,
    val areUserCertificatesTrusted: Boolean,
)
