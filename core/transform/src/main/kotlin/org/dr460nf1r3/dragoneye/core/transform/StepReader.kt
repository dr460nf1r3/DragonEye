package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

internal val OPTIONS: Json =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

internal fun interface StepReader {
    /** Throws a `SerializationException` if the options have another form. */
    fun read(options: JsonObject): Step
}

/** A transformation whose options are an object of the type [T]. */
internal inline fun <reified T> stepWith(crossinline apply: T.(List<Frame>, Zones) -> List<Frame>): StepReader =
    StepReader { options ->
        val read = OPTIONS.decodeFromJsonElement<T>(options)
        Step { frames, zones -> read.apply(frames, zones) }
    }
