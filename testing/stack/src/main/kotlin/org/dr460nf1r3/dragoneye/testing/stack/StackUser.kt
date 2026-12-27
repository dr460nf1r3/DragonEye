package org.dr460nf1r3.dragoneye.testing.stack

/** The users of `scripts/stack-setup.sh`, which have the Grafana roles Admin, Editor and Viewer. */
enum class StackUser(
    internal val login: String,
) {
    DRAGON("dragon"),
    EDITOR("editor"),
    VIEWER("viewer"),
    ;

    internal companion object {
        const val PASSWORD = "dragoneye"
    }
}
