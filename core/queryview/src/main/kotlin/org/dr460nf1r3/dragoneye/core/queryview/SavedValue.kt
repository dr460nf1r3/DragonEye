package org.dr460nf1r3.dragoneye.core.queryview

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** A value of a screen that is still there after the end of the process. Null until something writes it. */
public class SavedValue<T : Any>(
    private val saved: SavedStateHandle,
    private val key: String,
    private val format: KSerializer<T>,
) {
    public var value: T?
        get() = saved.get<String>(key)?.let { Json.decodeFromString(format, it) }
        set(value) {
            if (value == null) saved.remove<String>(key) else saved[key] = Json.encodeToString(format, value)
        }
}
