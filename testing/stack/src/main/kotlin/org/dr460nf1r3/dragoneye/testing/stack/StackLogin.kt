package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** The authorization code flow with PKCE of the client `dragoneye`, for tests that only need its result. */
internal class StackLogin(
    private val user: StackUser,
) {
    private val verifier = randomText()
    private val state = randomText()

    fun accessToken(): String {
        val callback = URI(ScriptedBrowser(user).authorize(authorizationUrl()))
        val answer = callback.query.split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
        check(answer["state"] == state) { "The redirect does not belong to this login" }
        return exchange(answer["code"] ?: error("Authelia refused the login: ${answer["error"]}"))
    }

    private fun authorizationUrl(): String {
        val challenge = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())
        val url = "${TestStack.issuer}/api/oidc/authorization".toHttpUrl().newBuilder()
        mapOf(
            "client_id" to TestStack.profile.clientId,
            "response_type" to "code",
            "redirect_uri" to REDIRECT,
            "scope" to "openid offline_access profile email groups",
            "state" to state,
            "nonce" to randomText(),
            "code_challenge" to BASE64.encodeToString(challenge),
            "code_challenge_method" to "S256",
        ).forEach { (name, value) -> url.addQueryParameter(name, value) }
        return url.toString()
    }

    private fun exchange(code: String): String {
        val form = FormBody.Builder()
        mapOf(
            "grant_type" to "authorization_code",
            "client_id" to TestStack.profile.clientId,
            "redirect_uri" to REDIRECT,
            "code" to code,
            "code_verifier" to verifier,
        ).forEach { (name, value) -> form.add(name, value) }
        val request =
            Request
                .Builder()
                .url("${TestStack.issuer}/api/oidc/token")
                .post(form.build())
                .build()
        return TestStack.client().newCall(request).execute().use { response ->
            check(response.isSuccessful) { "The token request gave HTTP ${response.code}" }
            val answer = Json.parseToJsonElement(response.body.string()).jsonObject
            answer.getValue("access_token").jsonPrimitive.content
        }
    }

    private companion object {
        const val REDIRECT = "org.dr460nf1r3.dragoneye:/oauth2redirect"
        const val RANDOM_BYTES = 32
        val BASE64: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()

        fun randomText(): String = BASE64.encodeToString(ByteArray(RANDOM_BYTES).also(SecureRandom()::nextBytes))
    }
}
