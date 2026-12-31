package org.dr460nf1r3.dragoneye.data.assistant

import okio.BufferedSource

// Some servers send it after the last event. It is no JSON.
private const val END = "[DONE]"

/**
 * The data of each server-sent event, as soon as it is complete. The name of an event is also in its data. An event
 * that the end of the stream cuts is left out.
 */
internal fun BufferedSource.serverEvents(): Sequence<String> =
    sequence {
        val data = mutableListOf<String>()
        var line = readUtf8Line()
        while (line != null && data != listOf(END)) {
            if (line.isEmpty()) {
                if (data.isNotEmpty()) yield(data.joinToString("\n"))
                data.clear()
            } else if (line.startsWith("data:")) {
                data += line.removePrefix("data:").removePrefix(" ")
            }
            line = readUtf8Line()
        }
    }
