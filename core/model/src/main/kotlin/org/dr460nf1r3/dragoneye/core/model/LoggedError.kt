package org.dr460nf1r3.dragoneye.core.model

/** Says that an [error] stopped the [work]. The message of an error can quote the data of the user, so it stays out. */
public fun Logger.stopped(
    work: String,
    error: Throwable,
) {
    val line = error.stackTrace.firstOrNull { it.className.startsWith("org.dr460nf1r3.") }
    val place = line?.run { " in $fileName:$lineNumber" }.orEmpty()
    warn("An error stopped $work: ${error.javaClass.simpleName}$place")
}
