package org.dr460nf1r3.dragoneye.core.backup

internal data class NewProfile(
    val entry: ProfileEntry,
    val data: List<NewData<*>>,
)
