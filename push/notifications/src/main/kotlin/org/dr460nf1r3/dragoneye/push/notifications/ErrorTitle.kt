package org.dr460nf1r3.dragoneye.push.notifications

import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.R as Texts

/** The same words as on the screens. A notification does not show an address or an answer of the server. */
@get:StringRes
internal val StackError.title: Int
    get() =
        when (this) {
            StackError.Unreachable -> Texts.string.ui_unreachable
            StackError.LocalNetworkBlocked -> Texts.string.ui_local_network
            StackError.UntrustedCertificate -> Texts.string.ui_certificate
            StackError.SignedOut -> Texts.string.ui_signed_out
            is StackError.RedirectedToLogin -> Texts.string.ui_redirected
            is StackError.Forbidden -> Texts.string.ui_forbidden
            StackError.NotFound -> Texts.string.ui_not_found
            is StackError.Server -> Texts.string.ui_server
            is StackError.QueryFailed -> Texts.string.ui_query
            StackError.StorageFailed -> Texts.string.ui_storage
            is StackError.Malformed -> Texts.string.ui_malformed
        }
