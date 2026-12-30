package org.dr460nf1r3.dragoneye.core.auth.backup

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.ServiceAccountToken
import org.dr460nf1r3.dragoneye.core.auth.session.SessionVault
import org.dr460nf1r3.dragoneye.core.auth.session.StoredRelay
import org.dr460nf1r3.dragoneye.core.auth.session.StoredSession
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

private const val RELAY = "https://relay.example.org"
private val OIDC = SAMPLE_PROFILE.login as LoginMethod.Oidc
private val HOME = SAMPLE_PROFILE.copy(relayUrl = RELAY)
private val NEXT = HOME.copy(id = ProfileId("next"), name = "Restored")
private val UNREADABLE = Outcome.Failure(StackError.StorageFailed)

/** The logins of one phone and of another one. */
class LoginPartsTest {
    private val storage = FakeSealedStorage()
    private val pending = FakePendingEnds()
    private val vault = SessionVault(storage, pending, FakeLogger())
    private val other = SessionVault(FakeSealedStorage(), FakePendingEnds(), FakeLogger())

    @Test
    fun `the session of each login method is the same for the new profile`() =
        runTest {
            val credentials =
                mapOf(
                    LoginMethod.Password to PasswordCredential("dragon", Secret("fire breath")),
                    LoginMethod.ServiceAccount to ServiceAccountToken(Secret("account-secret")),
                    OIDC to tokens(),
                )
            credentials.forEach { (login, credential) ->
                val session = sessionOf(HOME.copy(login = login), credential)
                vault.add(session).expectSuccess()

                move(
                    source = SessionPart(vault),
                    target = SessionPart(other),
                    from = session.profile,
                    to = NEXT.copy(login = login),
                )

                val expected = session.copy(profile = NEXT.copy(login = login))
                assertEquals(expected, other.read().expectSuccess().sessions[NEXT.id])
            }
        }

    @Test
    fun `the token of the relay is the same for the new profile`() =
        runTest {
            vault.keepRelay(RELAY)

            move(source = RelayTokenPart(vault), target = RelayTokenPart(other), from = HOME, to = NEXT)

            assertEquals(StoredRelay(RELAY, Secret("relay-secret")), other.read().expectSuccess().relays[NEXT.id])
        }

    /** The app would end such a session at the next request, and the relay never gets such a token. */
    @Test
    fun `a login that does not belong to the profile any more is not in the backup`() =
        runTest {
            vault.add(sessionOf(HOME, tokens())).expectSuccess()
            vault.keepRelay("https://old-relay.example.org")

            assertEquals(null, SessionPart(vault).contentOf(HOME.copy(grafanaUrl = "https://other.example.org")))
            assertEquals(null, SessionPart(vault).contentOf(HOME.copy(login = OIDC.copy(clientId = "other"))))
            assertEquals(null, RelayTokenPart(vault).contentOf(HOME))
            assertEquals(null, RelayTokenPart(vault).contentOf(HOME.copy(relayUrl = null)))
        }

    @Test
    fun `a sign-out that the phone could not write is not undone by a backup`() =
        runTest {
            vault.add(sessionOf(HOME, tokens())).expectSuccess()
            vault.keepRelay(RELAY)
            pending.add(PendingEnd(HOME.id, ProfileEnd.SIGNED_OUT))

            assertEquals(null, SessionPart(vault).contentOf(HOME))
            assertEquals(null, RelayTokenPart(vault).contentOf(HOME))
        }

    @Test
    fun `an unreadable or full storage is a failure and no missing login`() =
        runTest {
            vault.add(sessionOf(HOME, tokens())).expectSuccess()
            val content = checkNotNull(SessionPart(vault).contentOf(HOME))
            storage.isWritable = false
            assertEquals(UNREADABLE, SessionPart(vault).add(NEXT, content))
            storage.isReadable = false

            assertEquals(UNREADABLE, SessionPart(vault).read(HOME))
            assertEquals(UNREADABLE, RelayTokenPart(vault).read(HOME))
        }

    /** OkHttp throws for a header with such a sign, and a relay without an address can get no token. */
    @Test
    fun `a file cannot bring a login that the app would not store`() {
        val part = SessionPart(vault)
        val tokens = tokens()
        val refused =
            listOf(
                tokens.copy(bearer = Secret("a\nb")),
                tokens.copy(client = OIDC.copy(issuer = "https://other.example.org")),
                PasswordCredential("dragon", Secret("fire")),
            )

        assertTrue(part.isValid(HOME, contentWith(tokens)))
        assertEquals(emptyList<Any>(), refused.filter { part.isValid(HOME, contentWith(it)) })
        val account = HOME.copy(login = LoginMethod.ServiceAccount)
        assertFalse(part.isValid(account, contentWith(ServiceAccountToken(Secret("sëcret")))))
        val relay = RelayTokenPart(vault)
        assertEquals(
            listOf(true, false, false),
            listOf(HOME to "ok", HOME to "a b", HOME.copy(relayUrl = null) to "ok").map { (profile, token) ->
                relay.isValid(profile, RelayTokenContent(Secret(token)))
            },
        )
    }

    /** Only the first one lets the user work without a new login. */
    @Test
    fun `only the session counts as a login`() {
        assertEquals(true to false, SessionPart(vault).isLogin to RelayTokenPart(vault).isLogin)
    }

    private fun tokens() =
        OidcTokens(
            client = OIDC,
            bearer = Secret("bearer-secret"),
            refreshToken = Secret("refresh-secret"),
            renewAt = Instant.parse("2026-12-27T14:30:00Z"),
        )

    private fun sessionOf(
        profile: Profile,
        credential: Credential,
    ) = StoredSession(
        profile = profile,
        user = UserIdentity(login = "dragon", displayName = "Dragon", email = "dragon@example.org"),
        credential = credential,
    )

    private fun contentWith(credential: Credential) =
        SessionContent(login = "dragon", displayName = null, email = null, credential = credential)

    private suspend fun SessionVault.keepRelay(url: String) =
        update { it.copy(relays = mapOf(HOME.id to StoredRelay(url, Secret("relay-secret")))) }.expectSuccess()

    private suspend fun <T : Any> ProfilePart<T>.contentOf(profile: Profile): T? = read(profile).expectSuccess()

    // Over the text, because this is the way of a backup.
    private suspend fun <T : Any> move(
        source: ProfilePart<T>,
        target: ProfilePart<T>,
        from: Profile,
        to: Profile,
    ) {
        val text = Json.encodeToString(source.format, checkNotNull(source.contentOf(from)))
        val content = Json.decodeFromString(target.format, text)
        assertTrue(target.isValid(to, content))
        target.add(to, content).expectSuccess()
    }
}
