package org.dr460nf1r3.dragoneye.testing.stack

import okhttp3.FormBody
import okhttp3.Headers.Companion.toHeaders
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.coroutines.executeAsync
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.net.HttpURLConnection

/** Calls the test stack as a user, so a data module can test against real answers without the login of the app. */
class StackHttp(
    authorize: () -> String,
) : AuthenticatedHttp {
    private val authorization by lazy(authorize)

    constructor(user: StackUser) : this({ user.authorization().also(::createUser) })

    override suspend fun send(
        profile: Profile,
        request: ApiRequest,
    ): Outcome<ApiResponse> {
        val call =
            Request
                .Builder()
                .url(urlOf(profile, request))
                .method(request.method.name, bodyOf(request))
                .headers(request.headers.toHeaders())
                .header(name = "Authorization", value = authorization)
                .build()
        return TestStack
            .client()
            .newCall(call)
            .executeAsync()
            .use(::outcomeOf)
    }

    private fun urlOf(
        profile: Profile,
        request: ApiRequest,
    ): HttpUrl {
        val url = (profile.grafanaUrl + request.path).toHttpUrl().newBuilder()
        request.query.forEach { (name, value) -> url.addQueryParameter(name, value) }
        return url.build()
    }

    private fun bodyOf(request: ApiRequest): RequestBody? =
        when (val content = request.body) {
            is RequestContent.Json -> content.text.toRequestBody(JSON)
            is RequestContent.Form -> formOf(content)
            null -> if (request.method == ApiRequest.Method.POST) RequestBody.EMPTY else null
        }

    private fun formOf(content: RequestContent.Form): RequestBody {
        val form = FormBody.Builder()
        content.fields.forEach { (name, value) -> form.add(name, value) }
        return form.build()
    }

    private fun outcomeOf(response: Response): Outcome<ApiResponse> {
        val body = response.body.string()
        return when {
            response.isSuccessful || response.code == HttpURLConnection.HTTP_BAD_REQUEST -> {
                Outcome.Success(ApiResponse(response.code, body))
            }

            response.isRedirect -> {
                Outcome.Failure(StackError.RedirectedToLogin(response.request.url.host))
            }

            else -> {
                Outcome.Failure(errorOf(response.code, body))
            }
        }
    }

    private fun errorOf(
        status: Int,
        body: String,
    ): StackError =
        when (status) {
            HttpURLConnection.HTTP_UNAUTHORIZED -> StackError.SignedOut
            HttpURLConnection.HTTP_FORBIDDEN -> StackError.Forbidden(body)
            HttpURLConnection.HTTP_NOT_FOUND -> StackError.NotFound
            else -> StackError.Server(status, body)
        }

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}

// Grafana creates the user at the first request and refuses others at the same time. The app sends those again.
private fun createUser(authorization: String) {
    val url = "${TestStack.profile.grafanaUrl}/api/user".toHttpUrl()
    val request = Request.Builder().url(url).header(name = "Authorization", value = authorization)
    TestStack
        .client()
        .newCall(request.build())
        .execute()
        .close()
}
