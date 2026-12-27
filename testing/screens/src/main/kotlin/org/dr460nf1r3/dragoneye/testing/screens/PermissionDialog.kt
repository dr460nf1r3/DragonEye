package org.dr460nf1r3.dragoneye.testing.screens

import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat

/** Answers in place of the dialog of Android. */
class PermissionDialog :
    ActivityResultRegistry(),
    ActivityResultRegistryOwner {
    var isGranted: Boolean = false
    val requests: MutableList<Any?> = mutableListOf()
    override val activityResultRegistry: ActivityResultRegistry = this

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        requests += input
        dispatchResult(requestCode, isGranted)
    }
}
