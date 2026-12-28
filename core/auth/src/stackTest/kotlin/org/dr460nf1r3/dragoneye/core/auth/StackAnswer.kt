package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess

internal fun Outcome<ApiResponse>.json(): JsonElement = Json.parseToJsonElement(expectSuccess().body)

/** The user name in the answer of `/api/user`. */
internal fun Outcome<ApiResponse>.login(): String =
    json()
        .jsonObject
        .getValue("login")
        .jsonPrimitive
        .content
