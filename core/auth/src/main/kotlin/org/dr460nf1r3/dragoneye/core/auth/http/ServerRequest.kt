package org.dr460nf1r3.dragoneye.core.auth.http

import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

private val JSON = "application/json".toMediaType()
private val SAME_ADDRESS = StackError.Malformed("The relay and Grafana have the same address")

/**
 * The address at the server with the [baseUrl], which the user wrote. Fails if [otherUrl] is on the same server,
 * because the credential of one must never go to the other. Grafana and the relay thus need different hosts or ports.
 */
internal fun ApiRequest.addressAt(
    baseUrl: String,
    otherUrl: String?,
): Outcome<HttpUrl> {
    val url = (baseUrl.trimEnd('/') + path).toHttpUrlOrNull()
    val other = otherUrl?.toHttpUrlOrNull()
    return when {
        url == null -> Outcome.Failure(StackError.Malformed("The address of the server is not a URL"))
        url.host == other?.host && url.port == other.port -> Outcome.Failure(SAME_ADDRESS)
        else -> Outcome.Success(url.newBuilder().also(::addQuery).build())
    }
}

/** The [sign] function adds the credential. A write has a body in each case, because only a body can be one shot. */
internal fun ApiRequest.signedFor(
    address: HttpUrl,
    sign: (Request.Builder) -> Request.Builder,
): Request {
    val unsigned = Request.Builder().url(address).method(method.name, content())
    headers.forEach { (name, value) -> unsigned.header(name, value) }
    return sign(unsigned).tag(ByteLimit::class, byteLimit?.let { ByteLimit(it, Charsets.ISO_8859_1) }).build()
}

internal fun List<Pair<String, String>>.toForm(): FormBody =
    fold(FormBody.Builder()) { form, (name, value) -> form.add(name, value) }.build()

private fun ApiRequest.addQuery(url: HttpUrl.Builder) {
    query.forEach { (name, value) -> url.addQueryParameter(name, value) }
}

private fun ApiRequest.content(): RequestBody? =
    when (body) {
        is RequestContent.Form -> body.fields.toForm()
        is RequestContent.Json -> body.text.toRequestBody(JSON)
        null -> RequestBody.EMPTY.takeIf { method != ApiRequest.Method.GET }
    }?.let { if (isRead) it else OneShotBody(it) }
