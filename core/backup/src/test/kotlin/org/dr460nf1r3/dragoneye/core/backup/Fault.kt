package org.dr460nf1r3.dragoneye.core.backup

/** What happens at the write with this number. */
internal sealed interface Fault {
    data object None : Fault

    /** Only this write fails. */
    data class Fails(
        val at: Int,
    ) : Fault

    /** The storage is full from this write on. */
    data class Full(
        val from: Int,
    ) : Fault

    data class Ends(
        val at: Int,
        val isWritten: Boolean,
    ) : Fault
}
