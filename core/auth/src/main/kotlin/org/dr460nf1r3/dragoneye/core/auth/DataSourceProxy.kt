package org.dr460nf1r3.dragoneye.core.auth

import java.net.URLEncoder

/** The path of an API behind the data source proxy of Grafana. The [path] is relative to the address of the source. */
public fun proxyPath(
    sourceUid: String,
    path: String,
): String = "/api/datasources/proxy/uid/${pathSegment(sourceUid)}/$path"

/** Encodes a name, so it stays one part of a path. */
public fun pathSegment(text: String): String =
    URLEncoder.encode(text, Charsets.UTF_8).replace(oldValue = "+", newValue = "%20")
