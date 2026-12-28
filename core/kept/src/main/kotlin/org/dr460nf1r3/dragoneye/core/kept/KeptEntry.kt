package org.dr460nf1r3.dragoneye.core.kept

/** A [value] that belongs into the store, with the place where a later start finds it. */
public data class KeptEntry<T>(
    val kind: KeptKind<T>,
    val id: String,
    val value: Dated<T>,
    val title: String = "",
)

public fun KeptEntry<*>.toHeader(): KeptHeader =
    KeptHeader(
        kind = kind.name,
        version = kind.version,
        id = id,
        readAt = value.readAt,
        title = title,
        isEvictable = kind.isEvictable,
    )
