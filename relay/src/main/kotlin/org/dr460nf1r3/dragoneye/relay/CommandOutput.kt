package org.dr460nf1r3.dragoneye.relay

/** The answer of a command to the operator. The service writes to its log and never calls this. */
internal fun writeOutput(text: String) {
    println(text)
}

/** Why a command changed nothing. */
internal fun writeError(text: String) {
    System.err.println(text)
}
