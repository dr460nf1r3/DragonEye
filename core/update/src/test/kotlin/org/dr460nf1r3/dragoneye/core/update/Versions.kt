package org.dr460nf1r3.dragoneye.core.update

internal fun versionOf(text: String): ReleaseVersion = checkNotNull(ReleaseVersion.parse(text)) { text }
