package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.Credentials
import okhttp3.Request
import okhttp3.Response
import java.net.HttpURLConnection.HTTP_NOT_FOUND

/** A user whom Grafana does not know after [forget]. It is not a [StackUser], because other tests loop over those. */
object Newcomer {
    private const val LOGIN = "newcomer"

    fun browser(): ScriptedBrowser = ScriptedBrowser(LOGIN)

    /** Deletes the user in Grafana, which creates it again at the next request. */
    fun forget() {
        val id =
            asAdministrator("/api/users/lookup?loginOrEmail=$LOGIN", method = "GET") { response ->
                check(response.isSuccessful || response.code == HTTP_NOT_FOUND) { "HTTP ${response.code}" }
                Json.parseToJsonElement(response.body.string()).jsonObject["id"]
            }
        if (id != null) {
            asAdministrator("/api/admin/users/$id", method = "DELETE") { response ->
                check(response.isSuccessful) { "Grafana did not delete the user: HTTP ${response.code}" }
            }
        }
    }

    private fun <T> asAdministrator(
        path: String,
        method: String,
        read: (Response) -> T,
    ): T {
        val administrator = Credentials.basic(username = "admin", password = StackUser.PASSWORD)
        val request =
            Request
                .Builder()
                .url(TestStack.grafanaUrl + path)
                .method(method, body = null)
                .header(name = "Authorization", value = administrator)
                .build()
        return TestStack
            .client()
            .newCall(request)
            .execute()
            .use(read)
    }
}
