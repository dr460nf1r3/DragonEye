package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsContent

private const val BLOG = "https://grafana.com/blog/news.xml"

/** Grafana shows its own blog if the author did not set an address. */
internal fun newsOf(options: JsonObject): NewsContent = NewsContent(options.text("feedUrl") ?: BLOG)
