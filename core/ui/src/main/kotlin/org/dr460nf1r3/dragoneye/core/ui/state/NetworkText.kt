package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.ui.R

@get:StringRes
internal val NetworkState.title: Int
    get() =
        when (this) {
            NetworkState.NONE -> R.string.ui_no_network
            NetworkState.SIGN_IN_PAGE -> R.string.ui_sign_in_page
            NetworkState.BLOCKED -> R.string.ui_network_blocked
            NetworkState.CONNECTED -> R.string.ui_unreachable
        }

@get:StringRes
internal val NetworkState.hint: Int
    get() =
        when (this) {
            NetworkState.NONE -> R.string.ui_no_network_hint
            NetworkState.SIGN_IN_PAGE -> R.string.ui_sign_in_page_hint
            NetworkState.BLOCKED -> R.string.ui_network_blocked_hint
            NetworkState.CONNECTED -> R.string.ui_unreachable_hint
        }
