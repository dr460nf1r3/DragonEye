package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity

/** Who the user is. The user info endpoint and the ID token have the same names for it. */
@Serializable
internal class UserClaims(
    @SerialName("sub")
    val subject: String,
    @SerialName("preferred_username")
    private val login: String? = null,
    @SerialName("name")
    private val displayName: String? = null,
    private val email: String? = null,
) {
    /** Takes each claim that this source does not have from [other]. */
    fun orFrom(other: UserClaims): UserClaims =
        UserClaims(
            subject = subject,
            login = login ?: other.login,
            displayName = displayName ?: other.displayName,
            email = email ?: other.email,
        )

    /** Only the subject is always there, but it can be a random text that the user does not know. */
    fun toIdentity(): UserIdentity = UserIdentity(login ?: email ?: subject, displayName, email)
}
