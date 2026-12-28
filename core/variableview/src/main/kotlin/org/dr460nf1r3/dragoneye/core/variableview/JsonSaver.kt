package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.saveable.Saver
import kotlinx.serialization.json.Json

/** Keeps a state as text when Android ends the app. */
internal inline fun <reified T : Any> jsonSaver(): Saver<T, String> =
    Saver(save = { Json.encodeToString(it) }, restore = { Json.decodeFromString(it) })
