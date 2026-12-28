package org.dr460nf1r3.dragoneye.core.auth.oidc

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerMetadataTest {
    /** A large provider can have its issuer and its endpoints on two servers. */
    @Test
    fun `the user info endpoint is at the issuer or next to the token endpoint`() {
        val expected =
            mapOf(
                "https://auth.example.org/realm/userinfo" to true,
                "https://auth.example.org:443/userinfo" to true,
                "https://tokens.example.org/userinfo" to true,
                "https://auth.example.org:8443/userinfo" to false,
                "https://example.org/userinfo" to false,
                "https://auth.example.org.evil.example/userinfo" to false,
            )

        assertEquals(expected, expected.mapValues { (address) -> metadataWith(address).ownUserInfo != null })
    }

    private fun metadataWith(userInfo: String) =
        ServerMetadata(
            issuer = "https://auth.example.org/realm",
            authorization = "https://auth.example.org/authorize".toHttpUrl(),
            token = "https://tokens.example.org/token".toHttpUrl(),
            userInfo = userInfo.toHttpUrl(),
        )
}
