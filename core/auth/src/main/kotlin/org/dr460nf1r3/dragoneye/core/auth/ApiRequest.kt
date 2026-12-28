package org.dr460nf1r3.dragoneye.core.auth

/**
 * A call to the Grafana or the relay of a profile. The [path] follows the URL of the server and is already encoded,
 * [query] is not. The [headers] cannot replace the ones that the login and the connection set. With a [byteLimit], a
 * longer answer is a failure, and its body has one character for each byte (ISO 8859-1), so an image stays as it is.
 */
public data class ApiRequest(
    val method: Method,
    val path: String,
    val query: List<Pair<String, String>> = emptyList(),
    val body: RequestContent? = null,
    /** Set it for a POST that changes nothing. The client can send a read again, and never a write. */
    val isRead: Boolean = method == Method.GET,
    val headers: Map<String, String> = emptyMap(),
    val byteLimit: Long? = null,
) {
    init {
        require(PATH.matches(path)) { "The path must start with one slash, or the token can go to another host: $path" }
        headers.forEach { (name, value) ->
            require(HEADER_NAME.matches(name) && HEADER_VALUE.matches(value)) { "This is not one header: $name" }
            require(name.lowercase() !in RESERVED_HEADERS) { "The app sets this header itself: $name" }
        }
    }

    public enum class Method { GET, POST, PUT, PATCH, DELETE }

    private companion object {
        val PATH = Regex("/([^/].*)?")
        val HEADER_NAME = Regex("[A-Za-z0-9-]+")
        val HEADER_VALUE = Regex("[ -~]*")

        /** A reverse proxy can send the token to another service if a caller chooses the host. */
        val RESERVED_HEADERS =
            setOf("authorization", "proxy-authorization", "cookie", "host", "content-type") +
                setOf("content-length", "transfer-encoding", "connection", "accept-encoding")
    }
}
