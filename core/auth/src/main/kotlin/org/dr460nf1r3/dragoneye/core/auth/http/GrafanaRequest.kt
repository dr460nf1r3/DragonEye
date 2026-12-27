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
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential

private val JSON = "application/json".toMediaType()

/** Null if [grafanaUrl], which the user wrote, is not a URL. */
internal fun ApiRequest.addressAt(grafanaUrl: String): HttpUrl? {
    val url = (grafanaUrl.trimEnd('/') + path).toHttpUrlOrNull()?.newBuilder()
    query.forEach { (name, value) -> url?.addQueryParameter(name, value) }
    return url?.build()
}

internal fun ApiRequest.signedFor(
    address: HttpUrl,
    credential: Credential,
): Request = credential.sign(Request.Builder().url(address).method(method.name, content())).build()

internal fun List<Pair<String, String>>.toForm(): FormBody =
    fold(FormBody.Builder()) { form, (name, value) -> form.add(name, value) }.build()

private fun ApiRequest.content(): RequestBody? =
    when (body) {
        is RequestContent.Form -> body.fields.toForm()
        is RequestContent.Json -> body.text.toRequestBody(JSON)
        null -> RequestBody.EMPTY.takeIf { method == ApiRequest.Method.POST }
    }
