package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.serialization.Serializable

/** The last redirect that ended a login. [deniedCode] is null if the user is signed in. */
@Serializable
internal data class FinishedLogin(
    val redirectDigest: String,
    val deniedCode: String?,
)
