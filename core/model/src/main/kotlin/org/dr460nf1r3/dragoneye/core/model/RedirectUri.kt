package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The scheme of each [RedirectUri]. The manifest of the app has the same one. */
public const val REDIRECT_SCHEME: String = "org.dr460nf1r3.dragoneye"

/** Where the provider sends the browser at the end of a login. The provider compares the [address] as a text. */
@Serializable
public enum class RedirectUri(
    public val address: String,
) {
    @SerialName("singleSlash")
    SINGLE_SLASH("$REDIRECT_SCHEME:/oauth2redirect"),

    @SerialName("doubleSlash")
    DOUBLE_SLASH("$REDIRECT_SCHEME://oauth2redirect"),
}
