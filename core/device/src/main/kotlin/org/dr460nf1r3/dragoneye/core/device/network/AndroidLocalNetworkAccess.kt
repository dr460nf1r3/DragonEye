package org.dr460nf1r3.dragoneye.core.device.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import java.net.InetAddress
import java.net.UnknownHostException

/** A home server often has a public name with a private address, so [resolve] looks up the name. */
internal class AndroidLocalNetworkAccess(
    private val context: Context,
    private val resolve: (String) -> List<InetAddress> = { InetAddress.getAllByName(it).toList() },
) : LocalNetworkAccess {
    override fun isBlocked(host: String): Boolean = isPermissionMissing() && isLocal(host)

    private fun isPermissionMissing(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED

    private fun isLocal(host: String): Boolean =
        host.endsWith(".local") ||
            try {
                resolve(host).any { it.isPrivate() }
            } catch (_: UnknownHostException) {
                false
            }

    private fun InetAddress.isPrivate(): Boolean =
        isSiteLocalAddress || isLinkLocalAddress || this in SHARED_BY_CARRIERS || this in UNIQUE_LOCAL

    private companion object {
        val SHARED_BY_CARRIERS = IpNetwork("100.64.0.0", prefixLength = 10)
        val UNIQUE_LOCAL = IpNetwork("fc00::", prefixLength = 7)
    }
}
