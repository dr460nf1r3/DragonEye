package org.dr460nf1r3.dragoneye.core.auth

/** An answer with a 2xx status, or with 400, because Grafana puts the error of each query into that body. */
public data class ApiResponse(
    val status: Int,
    val body: String,
)
