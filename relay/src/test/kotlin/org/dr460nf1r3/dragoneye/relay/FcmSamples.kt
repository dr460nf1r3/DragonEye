package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.FcmApp
import org.junit.rules.TemporaryFolder
import java.net.URI
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.io.path.setPosixFilePermissions
import kotlin.io.path.writeText

internal const val PROJECT = "dragoneye-alerts"
internal const val EMAIL = "relay@dragoneye-alerts.iam.gserviceaccount.com"

internal val FCM_APP =
    FcmApp(projectId = PROJECT, applicationId = "1:42:android:1f", apiKey = "public-key", senderId = "42")

internal val RSA_KEYS: KeyPair by lazy {
    KeyPairGenerator.getInstance("RSA").run {
        initialize(2048)
        generateKeyPair()
    }
}

/** The lines between the marks of a PEM file. */
internal val PEM_LINES: List<String> by lazy {
    Base64
        .getMimeEncoder(64, "\n".encodeToByteArray())
        .encodeToString(RSA_KEYS.private.encoded)
        .lines()
}

internal fun serviceAccount(tokenUri: String) =
    FcmServiceAccount(
        projectId = PROJECT,
        tokenUri = URI(tokenUri),
        email = EMAIL,
        keyId = "key-1",
        key = RSA_KEYS.private,
    )

/** The file that the Google Cloud console gives, with other values for some of its lines. Null removes the line. */
internal fun serviceAccountJson(vararg changes: Pair<String, String?>): String {
    val lines = listOf("-----BEGIN PRIVATE KEY-----") + PEM_LINES + listOf("-----END PRIVATE KEY-----", "")
    val values =
        mapOf(
            "type" to "service_account",
            "project_id" to PROJECT,
            "private_key_id" to "key-1",
            "private_key" to lines.joinToString("\n"),
            "client_email" to EMAIL,
            "client_id" to "7",
            "token_uri" to "https://oauth2.googleapis.com/token",
            "universe_domain" to "googleapis.com",
        ) + changes
    return Json.encodeToString(values.filterValues { it != null })
}

internal fun googleServicesJson(
    project: String = PROJECT,
    application: String = "org.dr460nf1r3.dragoneye",
    keys: String = """[{ "current_key": "public-key" }]""",
): String =
    """
    {
      "project_info": { "project_number": "42", "project_id": "$project", "storage_bucket": "bucket" },
      "client": [
        {
          "client_info": {
            "mobilesdk_app_id": "1:42:android:2e",
            "android_client_info": { "package_name": "org.example.other" }
          },
          "oauth_client": [],
          "api_key": [{ "current_key": "other-key" }]
        },
        {
          "client_info": {
            "mobilesdk_app_id": "1:42:android:1f",
            "android_client_info": { "package_name": "$application" }
          },
          "oauth_client": [],
          "api_key": $keys,
          "services": { "appinvite_service": { "other_platform_oauth_client": [] } }
        }
      ],
      "configuration_version": "1"
    }
    """.trimIndent()

internal fun TemporaryFolder.fileOf(
    content: String,
    permissions: String = "rw-------",
): Path {
    val file = newFile().toPath()
    file.writeText(content)
    file.setPosixFilePermissions(PosixFilePermissions.fromString(permissions))
    return file
}
