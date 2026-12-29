package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The user and the organization of the login, for the variables `__user` and `__org`. */
@Serializable
public data class Account(
    val userId: String,
    val login: String,
    val email: String,
    val organizationId: String,
    val organization: String,
    /** The name that the newer API has for the organization. Null if the server has no such API. */
    val namespace: String? = null,
)
