package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class TokenInLogTest {
    private val rule = TokenInLog(Config.empty)

    @Test
    fun `finds a token or an authorization value in a log call`() {
        rule.assertFinds(
            "fun report() = logger.info(token)",
            "fun report() = logger.info(accessToken)",
            $$"""fun report() = logger.info("Refreshed with $refreshToken")""",
            $$"""fun report() = logger.info("Refreshed with ${tokens.idToken}")""",
            $$"""fun report() = logger.info("Refreshed with " + tokens.accessToken.value)""",
            "fun report() = logger.info(message = bearerToken)",
            "fun report() = logger.info(authorization)",
            $$"""fun report() = logger.info("Sent ${request.header("Authorization")}")""",
            $$"""fun report() = logger.info("Sent ${headers["authorization"]}")""",
            "fun report() = log.info(token)",
            "fun report() = logger?.info(token)",
            "fun report() = session.logger.info(token)",
            "fun report() = authLogger.info(token)",
            correction = "Log the token state, not its value",
        )
    }

    @Test
    fun `finds a password or a credential in a log call`() {
        rule.assertFinds(
            "fun report() = logger.info(password)",
            $$"""fun report() = logger.warn("Refused $userPassword")""",
            $$"""fun report() = logger.info("Refused ${login.password.value}")""",
            "fun report() = logger.info(credential)",
            $$"""fun report() = logger.info("Refused ${session.credentials}")""",
            "fun report() = logger.info(clientSecret)",
            correction = "Log the token state, not its value",
        )
    }

    @Test
    fun `accepts the state of a password`() {
        rule.assertAccepts(
            $$"""fun report() = logger.info("The password was refused")""",
            $$"""fun report() = logger.info("Checked: $passwordState")""",
            "fun check() = sessions.signIn(profile, userName, password)",
        )
    }

    @Test
    fun `accepts the state of a token`() {
        rule.assertAccepts(
            $$"""fun report() = logger.info("The access token expired")""",
            $$"""fun report() = logger.info("The Authorization header is missing")""",
            $$"""fun report() = logger.info("Refreshed: $tokenState")""",
        )
    }

    @Test
    fun `accepts a token in a call that is not to a logger`() {
        rule.assertAccepts(
            "fun load() = catalog.find(token)",
            "fun load() = dialog.show(token)",
            "fun load() = client.send(token)",
            "fun load() = refresh(token)",
        )
    }
}
