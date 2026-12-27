package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor

/** Forgets the distributor together with the last registration, as the library does. */
internal class FakeConnector(
    vararg installed: PushDistributor,
) : Connector {
    val installed = installed.toMutableList()
    val registered = mutableMapOf<String, String>()
    var isRegistrationPossible = true
    private var saved: String? = null

    override suspend fun installed(): List<PushDistributor> = installed

    override suspend fun saved(): String? = saved?.takeIf { name -> installed.any { it.packageName == name } }

    override suspend fun save(packageName: String) {
        saved = packageName
    }

    override suspend fun register(
        instance: String,
        vapidKey: String,
    ): Boolean {
        if (isRegistrationPossible) registered[instance] = vapidKey
        return isRegistrationPossible
    }

    override suspend fun unregister(instance: String) {
        registered -= instance
        if (registered.isEmpty()) saved = null
    }
}
