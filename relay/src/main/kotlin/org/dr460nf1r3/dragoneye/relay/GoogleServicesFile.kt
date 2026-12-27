package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.FcmApp
import java.nio.file.Path
import kotlin.io.path.readText

private const val DRAGONEYE = "org.dr460nf1r3.dragoneye"
private val JSON = Json { ignoreUnknownKeys = true }

/** The `google-services.json` of the Firebase console, which can have many apps of one project. */
@Serializable
internal class GoogleServicesFile private constructor(
    @SerialName("project_info") private val project: Project,
    @SerialName("client") private val clients: List<Client>,
) {
    private fun toApp(): FcmApp? {
        val client = clients.firstOrNull { it.info.android.applicationId == DRAGONEYE }
        val key = client?.usableKey()
        return if (client == null || key == null) {
            null
        } else {
            FcmApp(
                projectId = project.id,
                applicationId = client.info.id,
                apiKey = key,
                senderId = project.number,
            )
        }
    }

    @Serializable
    private data class Project(
        @SerialName("project_id") val id: String,
        @SerialName("project_number") val number: String,
    )

    @Serializable
    private class Client(
        @SerialName("client_info") val info: ClientInfo,
        @SerialName("api_key") private val keys: List<ApiKey>,
    ) {
        fun usableKey(): String? = keys.map(ApiKey::value).firstOrNull(String::isNotBlank)
    }

    @Serializable
    private data class ClientInfo(
        @SerialName("mobilesdk_app_id") val id: String,
        @SerialName("android_client_info") val android: AndroidInfo,
    )

    @Serializable
    private data class AndroidInfo(
        @SerialName("package_name") val applicationId: String,
    )

    @Serializable
    private data class ApiKey(
        @SerialName("current_key") val value: String,
    )

    companion object {
        /** The error does not quote the text, because the operator can confuse this file with the one of the key. */
        fun read(file: Path): FcmApp {
            val app = parse(file.readText())?.toApp()
            return requireNotNull(app) {
                "$file is not a google-services.json with an API key for the Android app $DRAGONEYE"
            }
        }

        private fun parse(text: String): GoogleServicesFile? =
            try {
                JSON.decodeFromString<GoogleServicesFile>(text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
