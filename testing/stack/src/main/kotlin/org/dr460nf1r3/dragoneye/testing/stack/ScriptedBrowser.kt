package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/** Does the browser part of a login: signs in to Authelia, accepts the consent and stops at the redirect to the app. */
class ScriptedBrowser internal constructor(
    private val login: String,
) {
    constructor(user: StackUser) : this(user.login)

    /** Gives the complete redirect URI, as the app receives it from the browser. */
    fun authorize(authorizationUrl: String): String {
        val page = authorizationUrl.toHttpUrl()
        val session = signIn()
        val consentPage = session.redirectOf(page).toHttpUrl()
        val consent =
            mapOf(
                "flow_id" to JsonPrimitive(consentPage.requireParameter("flow_id")),
                "client_id" to JsonPrimitive(page.requireParameter("client_id")),
                "consent" to JsonPrimitive(true),
                "pre_configure" to JsonPrimitive(false),
            )
        val answer = Json.parseToJsonElement(session.post("/api/oidc/consent", consent)).jsonObject
        val next = answer.getValue("data").jsonObject.getValue("redirect_uri")
        return session.redirectOf(next.jsonPrimitive.content.toHttpUrl())
    }

    private fun signIn(): Session {
        val credentials =
            mapOf(
                "username" to JsonPrimitive(login),
                "password" to JsonPrimitive(StackUser.PASSWORD),
                "keepMeLoggedIn" to JsonPrimitive(false),
            )
        return requestTo("/api/firstfactor", credentials).execute { response ->
            check(response.isSuccessful) { "Authelia refused the password of $login: HTTP ${response.code}" }
            Session(response.headers("Set-Cookie").joinToString("; ") { it.substringBefore(';') })
        }
    }

    /** Sends the cookie itself, because OkHttp refuses a cookie for a domain on its list of public suffixes. */
    private class Session(
        private val cookie: String,
    ) {
        fun post(
            path: String,
            content: Map<String, JsonPrimitive>,
        ): String =
            requestTo(path, content).header(name = "Cookie", value = cookie).execute { response ->
                check(response.isSuccessful) { "$path gave HTTP ${response.code}" }
                response.body.string()
            }

        fun redirectOf(page: HttpUrl): String =
            Request.Builder().url(page).header(name = "Cookie", value = cookie).execute { response ->
                checkNotNull(response.header("Location")) {
                    "Expected a redirect from ${page.encodedPath}, but got HTTP ${response.code}"
                }
            }
    }

    private companion object {
        val JSON = "application/json".toMediaType()

        fun HttpUrl.requireParameter(name: String): String =
            checkNotNull(queryParameter(name)) { "Expected $name in the address of $encodedPath" }

        fun requestTo(
            path: String,
            content: Map<String, JsonPrimitive>,
        ): Request.Builder =
            Request
                .Builder()
                .url(TestStack.issuer + path)
                .post(JsonObject(content).toString().toRequestBody(JSON))

        fun <T> Request.Builder.execute(read: (Response) -> T): T =
            TestStack
                .client()
                .newCall(build())
                .execute()
                .use(read)
    }
}
