package org.dr460nf1r3.dragoneye.core.dashboard.geo

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

private const val DEFAULT_GAZETTEER = "gazetteer/countries.json"
private val OWN_GAZETTEER =
    Regex(""".*/public/(?:build/)?(gazetteer/(?:countries\.json|usa-states\.json|airports\.geojson))""")
private val PUBLIC = Regex("""^/?(?:public/)?(?:build/)?""")

/** Reads the maps and tables of places that Grafana serves. Each refresh uses the same ones, so it keeps the last. */
public object GeoFiles {
    private const val MOST = 4
    private val gazetteers = Kept(::gazetteerOf)
    private val features = Kept(::featuresOf)

    /** Null if the [text] is not such a table. */
    public fun gazetteer(text: String): Gazetteer? = gazetteers.resultOf(text)

    /** Null if the [text] is not GeoJSON. */
    public fun features(text: String): List<GeoFeature>? = features.resultOf(text)

    /**
     * The path below `public/` for the [address] in a dashboard. The three tables of Grafana can have the address of
     * another server, from which it loads its own files. Another address does not change.
     */
    public fun gazetteerPath(address: String?): String {
        val path = address?.trim().orEmpty()
        val own = OWN_GAZETTEER.matchEntire("/$path")
        return if (path.isEmpty()) DEFAULT_GAZETTEER else own?.run { groupValues[1] } ?: pathOf(path)
    }

    public fun pathOf(address: String): String = address.trim().replaceFirst(PUBLIC, "")

    private class Kept<T : Any>(
        private val read: (JsonElement) -> T?,
    ) {
        private val results = LinkedHashMap<String, T>()

        fun resultOf(text: String): T? =
            synchronized(results) {
                val known = results.remove(text) ?: read(parsed(text))
                if (known != null) results[text] = known
                if (results.size > MOST) results.remove(results.keys.first())
                known
            }

        private fun parsed(text: String): JsonElement =
            try {
                Json.parseToJsonElement(text)
            } catch (_: SerializationException) {
                JsonNull
            }
    }
}
