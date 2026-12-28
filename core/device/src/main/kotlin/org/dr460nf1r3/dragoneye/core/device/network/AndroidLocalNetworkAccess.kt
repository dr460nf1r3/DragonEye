package org.dr460nf1r3.dragoneye.core.device.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.auth.network.LocalHosts

internal class AndroidLocalNetworkAccess(
    private val context: Context,
    private val hosts: LocalHosts = LocalHosts(),
) : LocalNetworkAccess {
    override suspend fun isBlocked(host: String): Boolean = isPermissionMissing() && host in hosts

    private fun isPermissionMissing(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
}
