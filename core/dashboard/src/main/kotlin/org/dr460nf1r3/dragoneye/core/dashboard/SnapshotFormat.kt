package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot

/** The text form of a snapshot. A query result can have NaN and infinite values, which JSON does not have. */
public object SnapshotFormat {
    // An older version of the app can have written a value that this one no longer has.
    private val json =
        Json {
            allowSpecialFloatingPointValues = true
            ignoreUnknownKeys = true
        }

    public fun encode(snapshot: DashboardSnapshot): String = json.encodeToString(snapshot)

    /** Throws `SerializationException` or `IllegalArgumentException` if another version of the app wrote [text]. */
    public fun decode(text: String): DashboardSnapshot = json.decodeFromString(text)
}
