package org.dr460nf1r3.dragoneye.core.auth

/**
 * A call to the Grafana or the relay of a profile. The [path] follows the URL of the server and is already encoded,
 * [query] is not.
 */
public data class ApiRequest(
    val method: Method,
    val path: String,
    val query: List<Pair<String, String>> = emptyList(),
    val body: RequestContent? = null,
    /** Set it for a POST that changes nothing. The client can send a read again, and never a write. */
    val isRead: Boolean = method == Method.GET,
) {
    init {
        require(PATH.matches(path)) { "The path must start with one slash, or the token can go to another host: $path" }
    }

    public enum class Method { GET, POST, PUT, DELETE }

    private companion object {
        val PATH = Regex("/([^/].*)?")
    }
}
