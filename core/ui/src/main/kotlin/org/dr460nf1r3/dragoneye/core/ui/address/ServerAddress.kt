package org.dr460nf1r3.dragoneye.core.ui.address

/** An address that a server sent. Each user who can edit there can write it, so only [AddressHost] can open it. */
@JvmInline
public value class ServerAddress(
    internal val text: String,
) : Address
