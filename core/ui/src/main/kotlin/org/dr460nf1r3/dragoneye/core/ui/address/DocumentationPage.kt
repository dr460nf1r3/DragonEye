package org.dr460nf1r3.dragoneye.core.ui.address

private const val SITE = "https://dr460nf1r3.github.io/dragoneye"

/** A section of the documentation of this project. The app has its address, so the user must not check it. */
public enum class DocumentationPage(
    path: String,
) : Address {
    LIVE_LOGS("logs/#new-lines-live"),
    ;

    public val page: String = "$SITE/$path"
}
