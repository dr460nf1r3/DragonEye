package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.notify.FcmApp

/** The relay sends with the [account], and the phones register with the [app]. */
internal data class FcmProject(
    val account: FcmServiceAccount,
    val app: FcmApp,
) {
    init {
        require(account.projectId == app.projectId) {
            "The key of the service account is for the Firebase project ${account.projectId}, " +
                "but google-services.json is for ${app.projectId}"
        }
    }

    companion object {
        fun read(files: FcmFiles): FcmProject =
            FcmProject(account = FcmServiceAccount.read(files.serviceAccount), app = GoogleServicesFile.read(files.app))
    }
}
