package org.dr460nf1r3.dragoneye.core.auth

public sealed interface RequestContent {
    public data class Json(
        val text: String,
    ) : RequestContent

    public data class Form(
        val fields: List<Pair<String, String>>,
    ) : RequestContent
}
