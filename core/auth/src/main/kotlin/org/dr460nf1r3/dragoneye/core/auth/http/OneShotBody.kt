package org.dr460nf1r3.dragoneye.core.auth.http

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink

/**
 * Keeps OkHttp from a second attempt. The first one can have saved a silence already, and a server ends the session
 * when it sees a refresh token again.
 */
internal class OneShotBody(
    private val content: RequestBody,
) : RequestBody() {
    override fun contentType(): MediaType? = content.contentType()

    override fun contentLength(): Long = content.contentLength()

    override fun isOneShot(): Boolean = true

    override fun writeTo(sink: BufferedSink) {
        content.writeTo(sink)
    }
}
