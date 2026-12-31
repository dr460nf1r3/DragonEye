package org.dr460nf1r3.dragoneye.core.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogStream

// Loki writes this value itself if it finds no name.
private const val UNKNOWN = "unknown_service"
private val PROGRAMS = listOf("service_name", "app", "application", "job", "container", "unit", "service")
private val HOSTS = listOf("host", "hostname", "nodename", "node", "instance", "pod")

/** The usual labels for a program and for the place where it runs. A stream does not need to have them. */
public data class StreamName(
    val program: String?,
    val host: String?,
)

public val LogStream.name: StreamName
    get() = StreamName(program = firstOf(PROGRAMS), host = firstOf(HOSTS))

private fun LogStream.firstOf(names: List<String>): String? =
    names.firstNotNullOfOrNull { name -> labels[name]?.takeIf { it.isNotEmpty() && it != UNKNOWN } }
