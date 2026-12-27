package org.dr460nf1r3.dragoneye.core.auth

/** What the browser step needs: the page to open and the scheme of the redirect that ends the step. */
public data class LoginRequest(
    val authorizationUrl: String,
    val redirectScheme: String,
)
