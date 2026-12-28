package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess

class FakeLocalNetworkAccess(
    val blockedHosts: MutableSet<String> = mutableSetOf(),
) : LocalNetworkAccess {
    override suspend fun isBlocked(host: String): Boolean = host in blockedHosts
}
