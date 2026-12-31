package org.dr460nf1r3.dragoneye.core.wear

/** Keeps the [Debts] after the end of the process. Both functions throw an `IOException` if the file does not work. */
public interface WatchDebts {
    public suspend fun read(): Debts

    public suspend fun update(change: (Debts) -> Debts)
}
