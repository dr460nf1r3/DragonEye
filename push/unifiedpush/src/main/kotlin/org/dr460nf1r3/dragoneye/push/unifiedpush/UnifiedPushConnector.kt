package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.unifiedpush.android.connector.UnifiedPush
import org.unifiedpush.android.connector.keys.DefaultKeyManager
import java.security.GeneralSecurityException

/** The library keeps its state in a database and its keys in the Android Keystore, so each call uses the [disk]. */
internal class UnifiedPushConnector(
    private val context: Context,
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : Connector {
    override suspend fun installed(): List<PushDistributor> =
        withContext(disk) { UnifiedPush.getDistributors(context).mapNotNull(::distributorIfInstalled) }

    override suspend fun saved(): String? = withContext(disk) { UnifiedPush.getSavedDistributor(context) }

    override suspend fun save(packageName: String) {
        withContext(disk) { UnifiedPush.saveDistributor(context, packageName) }
    }

    override suspend fun register(
        instance: String,
        vapidKey: String,
    ): Boolean =
        withContext(disk) {
            try {
                deleteLostKey(instance)
                UnifiedPush.register(context, instance = instance, vapid = vapidKey)
                true
            } catch (_: UnifiedPush.VapidNotValidException) {
                false
            } catch (_: GeneralSecurityException) {
                false
            }
        }

    override suspend fun unregister(instance: String) {
        withContext(disk) { UnifiedPush.unregister(context, instance) }
    }

    // The library makes a key only for an instance without one, also if it cannot decrypt the old one any more.
    private fun deleteLostKey(instance: String) {
        val keys = DefaultKeyManager(context)
        if (keys.exists(instance) && keys.getPublicKeySet(instance) == null) keys.delete(instance)
    }

    private fun distributorIfInstalled(packageName: String): PushDistributor? =
        try {
            val packages = context.packageManager
            val app = packages.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            PushDistributor(packageName, packages.getApplicationLabel(app).toString())
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
}
